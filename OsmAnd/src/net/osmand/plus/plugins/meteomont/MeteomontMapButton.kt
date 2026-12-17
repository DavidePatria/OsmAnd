package net.osmand.plus.plugins.meteomont

import android.content.Context
import android.util.AttributeSet
import net.osmand.plus.R
import net.osmand.plus.plugins.PluginsHelper
import net.osmand.plus.utils.ColorUtilities
import net.osmand.plus.views.controls.maphudbuttons.MapButton
import net.osmand.plus.views.mapwidgets.configure.buttons.MapButtonState

/**
 * Sidebar button for the Snow maps mode, like the weather layer button: a tap toggles the layer,
 * and Back leaves the mode (see MeteomontPlugin.enterSnowMode/exitSnowMode).
 */
class MeteomontMapButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : MapButton(context, attrs, defStyleAttr) {

    init {
        setOnClickListener { PluginsHelper.getPlugin(MeteomontPlugin::class.java)?.toggleSnowMode() }
    }

    override fun getButtonId(): String = "meteomont_snow"

    override fun getButtonState(): MapButtonState? = null

    override fun shouldShow(): Boolean = true

    /** Re-reads the icon/background colours after the mode changed. */
    fun refresh() = updateColors(nightMode)

    override fun updateColors(nightMode: Boolean) {
        val active = MeteomontLayerController.hasLayer()
        val colorId = if (active) {
            if (nightMode) R.color.icon_color_active_dark else R.color.icon_color_active_light
        } else {
            if (nightMode) R.color.icon_color_default_dark else R.color.icon_color_default_light
        }
        setIconColor(ColorUtilities.getColor(context, colorId))
        setBackgroundColors(
            ColorUtilities.getMapButtonBackgroundColor(context, nightMode),
            ColorUtilities.getMapButtonBackgroundPressedColor(context, nightMode),
        )
    }
}
