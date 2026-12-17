package net.osmand.plus.plugins.meteomont

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import net.osmand.aidlapi.OsmAndCustomizationConstants.DRAWER_METEOMONT_ID
import net.osmand.plus.OsmandApplication
import net.osmand.plus.R
import net.osmand.plus.activities.MapActivity
import net.osmand.plus.plugins.OsmandPlugin
import net.osmand.plus.settings.backend.preferences.CommonPreference
import net.osmand.plus.settings.enums.ThemeUsageContext
import net.osmand.plus.utils.UiUtilities
import net.osmand.plus.widgets.ctxmenu.ContextMenuAdapter
import net.osmand.plus.widgets.ctxmenu.callback.OnDataChangeUiAdapter
import net.osmand.plus.widgets.ctxmenu.callback.OnRowItemClick
import net.osmand.plus.widgets.ctxmenu.data.ContextMenuItem
import net.osmand.render.RenderingRuleProperty

/**
 * Debug-only Meteomont prototype control: enable it on the Plugins screen, then use the
 * Configure map row or the drawer entry. Nothing is fetched automatically on init, enable
 * or resume: the layer is reattached only from the in-memory cache, and downloads happen
 * exclusively through explicit user actions (show on a cold cache after confirmation,
 * or Refresh now).
 */
class MeteomontPlugin(app: OsmandApplication) : OsmandPlugin(app) {

    companion object {
        private const val PLUGIN_ID = "meteomont"
        private const val CONFIGURE_ROW_ID = "meteomont_configure"
    }

    /** Desired layer visibility. Persisted, but never triggers a download by itself. */
    val showLayerPref: CommonPreference<Boolean> =
        registerBooleanPreference("meteomont_show", false).makeGlobal()

    @Volatile
    private var lastError: String? = null

    // The most recent Configure-map row, so an action taken from the controls dialog can refresh
    // its status text without waiting for the menu to be reopened.
    private var configureRowItem: ContextMenuItem? = null
    private var configureRowAdapter: OnDataChangeUiAdapter? = null

    // Snow mode: the map button + a Back handler that leaves the mode (and hides the layer).
    private var mapActivity: MapActivity? = null
    private var mapButton: MeteomontMapButton? = null
    private var backCallback: OnBackPressedCallback? = null

    override fun getId(): String = PLUGIN_ID

    override fun getName(): String = app.getString(R.string.meteomont_name)

    override fun getDescription(linksEnabled: Boolean): CharSequence =
        app.getString(R.string.meteomont_plugin_descr)

    // No dedicated snowflake artwork exists in the project; the skiing pictogram is the
    // closest compiled snow icon (also used by the SkiMaps plugin).
    override fun getLogoResourceId(): Int = R.drawable.ic_action_skiing

    override fun registerLayers(context: Context, mapActivity: MapActivity?) = reconcile(mapActivity)

    override fun updateLayers(context: Context, mapActivity: MapActivity?) = reconcile(mapActivity)

    override fun mapActivityCreate(activity: MapActivity) = onMapActivityShown(activity)

    override fun mapActivityResume(activity: MapActivity) = onMapActivityShown(activity)

    override fun mapActivityResumeOnTop(activity: MapActivity) = onMapActivityShown(activity)

    override fun mapActivityPause(activity: MapActivity) = removeButton(activity)

    override fun mapActivityDestroy(activity: MapActivity) {
        removeButton(activity)
        unregisterBack()
        if (mapActivity === activity) mapActivity = null
    }

    private fun onMapActivityShown(activity: MapActivity) {
        mapActivity = activity
        addButton(activity)
        reconcile(activity)
    }

    /** Adds the persistent snow-mode button to the map HUD (idempotent). */
    private fun addButton(activity: MapActivity) {
        if (!isActive) return
        val controls = activity.mapLayers.mapControlsLayer ?: return
        val hud = controls.mapHudLayout ?: return
        val existing = mapButton
        if (existing != null) {
            // The HUD is rebuilt on resume; re-attach our button if it was detached.
            if (existing.parent == null) hud.addMapButton(existing)
            return
        }
        val button = LayoutInflater.from(activity)
            .inflate(R.layout.meteomont_map_button, hud, false) as MeteomontMapButton
        // addCustomMapButton only registers the button; addMapButton attaches/positions it in the HUD.
        hud.addMapButton(button)
        controls.addCustomMapButton(button)
        mapButton = button
    }

    private fun removeButton(activity: MapActivity) {
        val button = mapButton ?: return
        activity.mapLayers.mapControlsLayer.removeCustomMapButtons(listOf(button))
        mapButton = null
    }

    /** Snow mode on: shows the layer (from cache or after confirmation) and makes Back leave it. */
    fun enterSnowMode(force: Boolean = false, uiRefresh: (() -> Unit)? = null) = showLayer(force, uiRefresh)

    /** Snow mode off: hides the layer, drops the Back handler and reflects it on the button. */
    fun exitSnowMode() {
        showLayerPref.set(false)
        MeteomontLayerController.hideFromPlugin(app)
        unregisterBack()
        mapButton?.refresh()
        refreshConfigure()
    }

    fun toggleSnowMode() {
        if (isSnowMode()) exitSnowMode() else enterSnowMode()
    }

    fun isSnowMode(): Boolean = MeteomontLayerController.hasLayer()

    private fun registerBack() {
        val activity = mapActivity ?: return
        if (backCallback != null) return
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = exitSnowMode()
        }
        activity.onBackPressedDispatcher.addCallback(activity, callback)
        backCallback = callback
    }

    private fun unregisterBack() {
        backCallback?.remove()
        backCallback = null
    }

    /**
     * Guaranteed cleanup: disabling the plugin removes the overlay, the button and the Back handler.
     * Passive updateLayers/registerLayers callbacks never hide anything (they also run for disabled
     * plugins), so debug-driven layer sessions stay untouched.
     */
    override fun disable(application: OsmandApplication) {
        super.disable(application)
        showLayerPref.set(false)
        MeteomontLayerController.hideFromPlugin(application)
        unregisterBack()
        mapButton?.let { application.osmandMap?.mapLayers?.mapControlsLayer?.removeCustomMapButtons(listOf(it)) }
        mapButton = null
    }

    /**
     * Re-attaches the cached desired layer without repeated rebuilds, and only while the
     * plugin is active with the layer switched on: a cold cache stays an honest "no data"
     * until the user explicitly refreshes, and an already present layer (including any
     * debug-shown one) is left alone.
     */
    private fun reconcile(mapActivity: MapActivity?) {
        if (mapActivity == null || !isActive || !showLayerPref.get()) return
        if (MeteomontLayerController.hasLayer()) { registerBack(); return }
        if (MeteomontLayerController.isLoading()) return
        if (MeteomontData.cachedGroups() == null) return
        MeteomontLayerController.showFromPlugin(app) { error -> onShowFinished(error, notifyError = false) }
        registerBack()
    }

    override fun registerLayerContextMenuActions(
        adapter: ContextMenuAdapter,
        mapActivity: MapActivity,
        customRules: List<RenderingRuleProperty>
    ) {
        if (!isEnabled()) return
        val item = ContextMenuItem(CONFIGURE_ROW_ID)
            .setTitleId(R.string.meteomont_name, mapActivity)
            .setDescription(statusText())
            .setSecondaryDescription(visibilitySummary())
            .setSelected(showLayerPref.get())
            .setColor(app, if (showLayerPref.get()) R.color.osmand_orange else ContextMenuItem.INVALID_ID)
            .setIcon(R.drawable.ic_action_skiing)
            .setSecondaryIcon(R.drawable.ic_action_additional_option)
            .setListener(object : OnRowItemClick() {
                override fun onRowItemClick(uiAdapter: OnDataChangeUiAdapter, view: View, item: ContextMenuItem): Boolean {
                    // The row opens the controls; the switch alone toggles visibility.
                    configureRowItem = item
                    configureRowAdapter = uiAdapter
                    showControlDialog(mapActivity)
                    return false
                }

                override fun onContextMenuClick(uiAdapter: OnDataChangeUiAdapter?, view: View?, item: ContextMenuItem, isChecked: Boolean): Boolean {
                    configureRowItem = item
                    configureRowAdapter = uiAdapter
                    if (isChecked) {
                        confirmShow(mapActivity) {
                            // Bounded rebind: never touch the Configure screen once its view is
                            // detached or its activity is gone.
                            if (view?.isAttachedToWindow == true && !mapActivity.isDestroyed) {
                                refreshRow(item, uiAdapter)
                            }
                        }
                    } else {
                        exitSnowMode()
                        refreshRow(item, uiAdapter)
                    }
                    return false
                }
            })
        configureRowItem = item
        configureRowAdapter = null
        adapter.addItem(item)
    }

    /** Rebinds the open Configure-map row, if its fragment is still added; safe no-op otherwise. */
    private fun refreshConfigure() {
        val item = configureRowItem ?: return
        val adapter = configureRowAdapter
        if (adapter is Fragment && !adapter.isAdded) return
        runCatching { refreshRow(item, adapter) }
    }

    override fun registerOptionsMenuItems(mapActivity: MapActivity, helper: ContextMenuAdapter) {
        if (!isActive) return
        helper.addItem(ContextMenuItem(DRAWER_METEOMONT_ID)
            .setTitleId(R.string.meteomont_name, mapActivity)
            .setIcon(R.drawable.ic_action_skiing)
            .setListener { _: OnDataChangeUiAdapter?, _: View?, _: ContextMenuItem?, _: Boolean ->
                showControlDialog(mapActivity)
                true
            })
    }

    /**
     * Explicit enable: a cold cache must confirm the download first. [uiRefresh] restores the
     * row when the download is declined and re-reads it after the fetch completes.
     */
    private fun confirmShow(activity: FragmentActivity, uiRefresh: (() -> Unit)?) {
        if (MeteomontData.cachedGroups() != null) {
            showLayer(force = false, uiRefresh = uiRefresh)
            return
        }
        AlertDialog.Builder(themed(activity))
            .setTitle(R.string.meteomont_download_confirm_title)
            .setMessage(R.string.meteomont_download_confirm_message)
            .setPositiveButton(R.string.shared_string_download) { _, _ ->
                showLayer(force = false, uiRefresh = uiRefresh)
            }
            .setNegativeButton(R.string.shared_string_cancel) { _, _ ->
                uiRefresh?.invoke()
            }
            // Back press or outside touch also means "no download": the row must not stay ON.
            .setOnCancelListener { uiRefresh?.invoke() }
            .show()
    }

    private fun showLayer(force: Boolean, uiRefresh: (() -> Unit)? = null) {
        // A stale confirmation/dialog callback must not register a newer show request and
        // resurrect the layer after the plugin was disabled. Explicit Off is unaffected.
        if (!isActive) return
        showLayerPref.set(true)
        lastError = null
        // When the caller has no row of its own (dialog/drawer), refresh the open Configure row.
        val refresh = uiRefresh ?: { refreshConfigure() }
        MeteomontLayerController.showFromPlugin(app, force) { error ->
            onShowFinished(error, notifyError = true, uiRefresh = refresh)
        }
        registerBack()
        mapButton?.refresh()
        // The intent changed: re-read the row now (selected/on-off, loading once reported).
        refresh()
    }

    /**
     * Async completion: never changes the desired visibility, and never touches views,
     * adapters or the captured activity directly. A hide/disable may have cancelled the
     * operation in flight; such a stale callback stays silent. [uiRefresh] is the caller's
     * own bounded rebind, invoked only while the plugin still wants the layer shown.
     */
    private fun onShowFinished(error: Throwable?, notifyError: Boolean, uiRefresh: (() -> Unit)? = null) {
        app.runInUIThread {
            if (!isActive || !showLayerPref.get()) return@runInUIThread
            lastError = error?.let { it.message ?: it.toString() }
            if (error != null && notifyError) {
                Toast.makeText(app,
                    app.getString(R.string.meteomont_status_error, lastError), Toast.LENGTH_LONG).show()
            }
            uiRefresh?.invoke()
        }
    }

    private fun showControlDialog(activity: FragmentActivity) {
        val labels = ArrayList<String>()
        val actions = ArrayList<() -> Unit>()
        fun action(labelRes: Int, block: () -> Unit) {
            labels.add(app.getString(labelRes))
            actions.add(block)
        }
        // Labels follow the actual layer state, not the persisted intent.
        if (MeteomontLayerController.hasLayer()) {
            action(R.string.meteomont_hide) {
                exitSnowMode()
            }
            action(R.string.meteomont_focus_all) {
                MeteomontLayerController.focusAllFromPlugin(app)
            }
        } else {
            action(R.string.meteomont_show) { confirmShow(activity, null) }
        }
        action(R.string.meteomont_refresh) { showLayer(force = true) }
        // The status goes into the title: a message would hide the action list on the
        // standard AlertController.
        AlertDialog.Builder(themed(activity))
            .setTitle(app.getString(R.string.meteomont_dialog_title, statusText()))
            .setItems(labels.toTypedArray()) { _, which -> actions[which]() }
            .setNegativeButton(R.string.shared_string_close, null)
            .show()
    }

    /** Honest status of the source: loading, last error, no data, or count + reference date. */
    private fun statusText(): String {
        if (MeteomontLayerController.isLoading()) {
            return app.getString(R.string.meteomont_status_loading)
        }
        lastError?.let { return app.getString(R.string.meteomont_status_error, it) }
        val groups = MeteomontData.cachedGroups()
        if (groups.isNullOrEmpty()) {
            return app.getString(R.string.meteomont_status_no_data)
        }
        val reference = groups.map { it.reference }.firstOrNull { it != "—" } ?: "—"
        return app.getString(R.string.meteomont_status_loaded, groups.size, reference)
    }

    private fun visibilitySummary(): String =
        app.getString(if (showLayerPref.get()) R.string.shared_string_on else R.string.shared_string_off)

    private fun refreshRow(item: ContextMenuItem, uiAdapter: OnDataChangeUiAdapter?) {
        item.setSelected(showLayerPref.get())
        item.setColor(app, if (showLayerPref.get()) R.color.osmand_orange else ContextMenuItem.INVALID_ID)
        item.setDescription(statusText())
        item.setSecondaryDescription(visibilitySummary())
        uiAdapter?.onDataSetChanged()
    }

    private fun themed(activity: FragmentActivity): Context =
        UiUtilities.getThemedContext(activity, app.daynightHelper.isNightMode(ThemeUsageContext.APP))
}