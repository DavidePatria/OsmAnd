package net.osmand.plus.plugins.junction

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.view.ContextThemeWrapper
import com.google.android.material.appbar.MaterialToolbar
import net.osmand.plus.R
import net.osmand.plus.base.BaseFullScreenFragment
import net.osmand.plus.plugins.PluginsHelper
import net.osmand.plus.widgets.ui.GroupFooterView
import net.osmand.plus.widgets.ui.SegmentedList
import net.osmand.plus.widgets.ui.SettingRow

/** The existing per-profile preference is owned by the optional plugin. */
class JunctionSettingsFragment : BaseFullScreenFragment() {

	override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
		val theme = if (nightMode) R.style.OsmandMaterialDarkTheme else R.style.OsmandMaterialLightTheme
		val context = ContextThemeWrapper(requireContext(), theme)
		val view = inflater.cloneInContext(context).inflate(R.layout.fragment_junction_settings, container, false)
		view.findViewById<MaterialToolbar>(R.id.toolbar).apply {
			setTitle(R.string.junction_plugin_name)
			setNavigationOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
		}
		return view
	}

	override fun onResume() {
		super.onResume()
		val view = requireView()
		val plugin = PluginsHelper.getEnabledPlugin(JunctionPlugin::class.java)
		SegmentedList.apply(view.findViewById(R.id.junction_settings_group))
		view.findViewById<View>(R.id.junction_settings_group).visibility =
			if (plugin != null) View.VISIBLE else View.GONE
		view.findViewById<GroupFooterView>(R.id.junction_profile_footer).apply {
			visibility = if (plugin != null) View.VISIBLE else View.GONE
			setText(getString(R.string.junction_profile_description, appMode.toHumanString()))
		}
		if (plugin != null) {
			SettingRow(view.findViewById(R.id.junction_connect_row)).apply {
				setIcon(null)
				hideSwitch()
				setTitle(R.string.junction_companion_connect)
				setSubtitle(getString(R.string.junction_companion_connect_summary))
				setOnClickListener { plugin.connectToWatch() }
			}
			val row = SettingRow(view.findViewById(R.id.junction_auto_start_row))
			row.setIcon(null)
			row.setTitle(R.string.junction_companion_auto_start)
			row.setSubtitle(getString(R.string.junction_companion_auto_start_summary))
			row.setChecked(plugin.autoStart.getModeValue(appMode))
			row.setOnClickListener {
				if (plugin.isEnabled) {
					plugin.autoStart.setModeValue(appMode, !plugin.autoStart.getModeValue(appMode))
					row.setChecked(plugin.autoStart.getModeValue(appMode))
				}
			}
			val openRow = SettingRow(view.findViewById(R.id.junction_open_watch_row))
			openRow.setIcon(null)
			openRow.setTitle(R.string.junction_companion_open_watch)
			openRow.setSubtitle(getString(R.string.junction_companion_open_watch_summary))
			openRow.setChecked(plugin.autoOpenWatch.getModeValue(appMode))
			openRow.setOnClickListener {
				if (plugin.isEnabled) {
					plugin.autoOpenWatch.setModeValue(appMode, !plugin.autoOpenWatch.getModeValue(appMode))
					openRow.setChecked(plugin.autoOpenWatch.getModeValue(appMode))
				}
			}
		}
	}

	override fun getStatusBarColorId(): Int = if (nightMode) R.color.surface_dark else R.color.surface_light
}
