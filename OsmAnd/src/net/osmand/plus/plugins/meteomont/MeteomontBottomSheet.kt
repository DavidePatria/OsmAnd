package net.osmand.plus.plugins.meteomont

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.FragmentActivity
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import net.osmand.plus.R

/** Live group detail, shown as a bottom sheet that opens small and expands by dragging. */
class MeteomontBottomSheet : BottomSheetDialogFragment() {
    /** True once a cached group was rendered; false when the cache is empty (e.g. after process reclamation). */
    private var groupLoaded = false

    private fun openUrl(url: String) {
        val context = requireContext()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (noBrowser: ActivityNotFoundException) {
            Toast.makeText(context, R.string.meteomont_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun isWebLink(link: String): Boolean {
        val uri = Uri.parse(link)
        val scheme = uri.scheme
        return ("http".equals(scheme, true) || "https".equals(scheme, true)) && !uri.host.isNullOrBlank()
    }

    private fun legendIcon(context: Context, asset: String, label: String): View {
        val size = (64 * resources.displayMetrics.density).toInt()
        val width = (80 * resources.displayMetrics.density).toInt()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(ImageView(context).apply {
                contentDescription = label
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(size, size)
                MeteomontLegendIcons.load(context, asset) { bitmap -> post { if (bitmap != null) setImageBitmap(bitmap) } }
            })
            addView(TextView(context).apply {
                text = label; textSize = 11f; gravity = Gravity.CENTER
                maxLines = 2
                layoutParams = LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT)
            })
        }
    }

    /**
     * Danger diamonds + avalanche-problem icons, mirroring the source site's own legend, with
     * links to its two explanation pages (danger scale, avalanche problems).
     */
    private fun legendView(context: Context): View {
        val density = resources.displayMetrics.density
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * density).toInt(), (8 * density).toInt(), (16 * density).toInt(), (8 * density).toInt())
        }
        fun sectionTitle(resId: Int) = column.addView(TextView(context).apply {
            setText(resId); textSize = 15f; setTypeface(typeface, Typeface.BOLD)
            setPadding((8 * density).toInt(), (12 * density).toInt(), 0, (4 * density).toInt())
        })
        fun addRow(items: List<Pair<String, String>>) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding((4 * density).toInt(), 0, (4 * density).toInt(), 0)
            }
            for ((asset, label) in items) row.addView(legendIcon(context, asset, label))
            column.addView(HorizontalScrollView(context).apply { addView(row) })
        }
        sectionTitle(R.string.meteomont_legend_danger_title)
        addRow(listOf(
            "danger-4-5.png" to "4 / 5",
            "danger-3.png" to "3",
            "danger-2.png" to "2",
            "danger-1.png" to "1",
            "danger-0.png" to getString(R.string.meteomont_legend_no_snow),
            "danger-0e.png" to getString(R.string.meteomont_legend_no_forecast)))
        sectionTitle(R.string.meteomont_legend_problems_title)
        addRow(listOf(
            "problem-new-snow.png" to getString(R.string.meteomont_problem_new_snow),
            "problem-wind-slab.png" to getString(R.string.meteomont_problem_wind_slab),
            "problem-persistent-weak-layer.png" to getString(R.string.meteomont_problem_persistent_weak_layer),
            "problem-wet-snow.png" to getString(R.string.meteomont_problem_wet_snow),
            "problem-gliding-snow.png" to getString(R.string.meteomont_problem_gliding_snow),
            "problem-cornices.png" to getString(R.string.meteomont_problem_cornices)))
        column.addView(Button(context).apply {
            setText(R.string.meteomont_legend_danger_title)
            setOnClickListener { openUrl("https://meteomont.carabinieri.it/scala-pericolo") }
        })
        column.addView(Button(context).apply {
            setText(R.string.meteomont_legend_problems_title)
            setOnClickListener { openUrl("https://meteomont.carabinieri.it/problemi-valanghe") }
        })
        return NestedScrollView(context).apply { addView(column) }
    }

    private fun showLegend(context: Context) {
        AlertDialog.Builder(context)
            .setTitle(R.string.meteomont_legend_title)
            .setView(legendView(context))
            .setPositiveButton(R.string.shared_string_close, null)
            .show()
    }

    /**
     * Minimal sheet for an area the source does not forecast (external provider or off-season):
     * just the name and, when the source provides one, the link to that provider — no empty fields.
     */
    private fun noDataView(context: Context, data: MeteomontGroup): View {
        val density = resources.displayMetrics.density
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((20 * density).toInt(), (16 * density).toInt(), (20 * density).toInt(), (16 * density).toInt())
        }
        root.addView(TextView(context).apply {
            text = data.name; textSize = 25f; setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, (20 * density).toInt())
        })
        val external = isWebLink(data.externalLink)
        root.addView(TextView(context).apply {
            text = getString(if (external) R.string.meteomont_external_note
            else R.string.meteomont_no_forecast)
            textSize = 17f
            setPadding(0, 0, 0, (20 * density).toInt())
        })
        if (external) {
            root.addView(Button(context).apply {
                setText(R.string.meteomont_report_external)
                setOnClickListener { openUrl(data.externalLink) }
            })
        }
        root.addView(Button(context).apply {
            setText(R.string.meteomont_legend)
            setOnClickListener { showLegend(context) }
        })
        return NestedScrollView(context).apply { addView(root) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        // Safe argument access: the fragment may be restored after process death with no arguments.
        val groupId = arguments?.getString(ARG_ID)
        // Cache-only lookup: after ordinary process reclamation the in-memory cache is empty and
        // MeteomontData.load() would run both feed GETs synchronously on the main thread.
        val data = groupId?.let { id -> MeteomontData.cachedGroups()?.firstOrNull { it.id == id } }
            ?: return unavailableView()
        groupLoaded = true
        // No Meteomont forecast (external provider or off-season): the sheet must not show a column
        // of empty fields — just the name and, when the source provides one, the external link.
        if (!data.hasForecast) return noDataView(requireContext(), data)
        val context = requireContext()
        val density = resources.displayMetrics.density
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((20 * density).toInt(), (16 * density).toInt(), (20 * density).toInt(), (16 * density).toInt())
        }
        fun line(value: String, size: Float = 17f, bold: Boolean = false) {
            root.addView(TextView(context).apply {
                text = value; textSize = size
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 0, 0, (20 * density).toInt())
            })
        }
        fun icon(key: String, label: Int, width: Int, height: Int): ImageView = ImageView(context).apply {
            contentDescription = getString(label)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.WHITE)
            val padding = (4 * density).toInt()
            setPadding(padding, padding, padding, padding)
            layoutParams = LinearLayout.LayoutParams((width * density).toInt(), (height * density).toInt())
            val name = data.value(key)
            MeteomontIcons.load(context, name) { bitmap -> post { if (bitmap != null) setImageBitmap(bitmap) } }
        }
        val heading = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        heading.addView(TextView(context).apply {
            text = data.name; textSize = 25f; setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(0, 0, (12 * density).toInt(), (20 * density).toInt())
        })
        heading.addView(icon("gradoPericoloRiepImg", R.string.meteomont_danger_symbol, 78, 64))
        root.addView(heading)
        line(getString(R.string.meteomont_reference, data.reference), 14f)
        val codes = data.dangerCodes
        val level = codes.singleOrNull()?.toIntOrNull()?.takeIf { it in 1..5 }
        val dangerLabel = when {
            level != null -> getString(R.string.meteomont_danger, level.toString())
            codes.isNotEmpty() ->
                resources.getQuantityString(R.plurals.meteomont_danger_codes, codes.size, codes.joinToString(", "))
            data.hasForecast -> getString(R.string.meteomont_unavailable)
            else -> getString(R.string.meteomont_danger_none)
        }
        line(dangerLabel, 23f, true)
        line(getString(R.string.meteomont_snow_altitude, data.value("quotaN"), data.value("quotaS")))
        val indicators = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, (20 * density).toInt())
        }
        for ((key, label) in listOf("gradoPericoloImg" to R.string.meteomont_danger_symbol,
                "situazioneTipoImg" to R.string.meteomont_problem_symbol,
                "esposizioneImg" to R.string.meteomont_aspect_symbol)) {
            indicators.addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(icon(key, label, 66, 66))
                addView(TextView(context).apply {
                    setText(label); textSize = 12f; gravity = Gravity.CENTER
                    setPadding(0, (6 * density).toInt(), 0, 0)
                })
            })
        }
        root.addView(indicators)
        line(getString(R.string.meteomont_snow_depth, data.value("hNeve")))
        line(getString(R.string.meteomont_fresh_snow, data.value("hNeveFresca")))
        line(getString(R.string.meteomont_observation_altitude, data.value("quotaNeve")))
        line(getString(R.string.meteomont_geometry, data.polygons.size, data.holes), 14f)
        line(getString(R.string.meteomont_source), 14f)
        // The native bulletin route only accepts the feed's numeric sector/subsector codes.
        val numericCodes = data.sectorCode.isNotEmpty() && data.subSectorCode.isNotEmpty() &&
            data.sectorCode.all(Char::isDigit) && data.subSectorCode.all(Char::isDigit)
        when {
            data.referenceDate != null && numericCodes -> root.addView(Button(context).apply {
                setText(R.string.meteomont_report)
                setOnClickListener {
                    openUrl("https://servizimeteomont.csifa.carabinieri.it/api/meteomontweb/bollettino/getbollettinocl/I/${data.sectorCode}/${data.subSectorCode}/cl/${data.reference}")
                }
            })
            isWebLink(data.externalLink) -> root.addView(Button(context).apply {
                setText(R.string.meteomont_report_external)
                setOnClickListener { openUrl(data.externalLink) }
            })
            else -> line(getString(R.string.meteomont_no_forecast), 14f)
        }
        root.addView(Button(context).apply {
            setText(R.string.meteomont_legend)
            setOnClickListener { showLegend(context) }
        })
        return NestedScrollView(context).apply { addView(root) }
    }

    /** Localized stand-in shown when the requested group is not in the in-memory cache; no loading, no dismiss. */
    private fun unavailableView(): View {
        val context = requireContext()
        val density = resources.displayMetrics.density
        val message = TextView(context).apply {
            text = getString(R.string.meteomont_data_unavailable)
            textSize = 17f
            setPadding((20 * density).toInt(), (16 * density).toInt(), (20 * density).toInt(), (16 * density).toInt())
        }
        return NestedScrollView(context).apply { addView(message) }
    }

    override fun onStart() {
        super.onStart()
        // Without cached data the sheet only shows the unavailable message; keep the default
        // bottom-sheet behaviour (outside-tap and swipe-down dismissal) instead of re-styling.
        if (!groupLoaded) return
        val dialog = dialog as? BottomSheetDialog ?: return
        val sheet = dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet) ?: return
        val behavior = BottomSheetBehavior.from(sheet)
        behavior.peekHeight = (resources.displayMetrics.heightPixels * 0.4f).toInt()
        behavior.state = BottomSheetBehavior.STATE_COLLAPSED
    }

    companion object {
        const val TAG = "meteomont_sheet"
        private const val ARG_ID = "group_id"

        fun show(activity: FragmentActivity, groupId: String) {
            if (activity.supportFragmentManager.findFragmentByTag(TAG) == null) {
                MeteomontBottomSheet().apply { arguments = bundleOf(ARG_ID to groupId) }
                    .show(activity.supportFragmentManager, TAG)
            }
        }
    }
}
