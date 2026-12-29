package com.shizuku.appmgr

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView

class AppListAdapter(
    private val activity: Activity,
    private var data: List<AppInfo>
) : BaseAdapter() {

    private val inflater = LayoutInflater.from(activity)
    private val pm = activity.packageManager

    fun setData(list: List<AppInfo>) {
        data = list
        notifyDataSetChanged()
    }

    override fun getCount(): Int = data.size

    override fun getItem(position: Int): AppInfo = data[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: inflater.inflate(R.layout.row_app, parent, false)
        val icon = view.findViewById<ImageView>(R.id.icon)
        val label = view.findViewById<TextView>(R.id.label)
        val pkg = view.findViewById<TextView>(R.id.packageName)
        val badgeType = view.findViewById<TextView>(R.id.badgeType)
        val badgeState = view.findViewById<TextView>(R.id.badgeState)

        val info = data[position]
        label.text = info.label
        pkg.text = info.packageName
        icon.setImageDrawable(pm.getApplicationIcon(info.appInfo))
        badgeType.text = activity.getString(
            if (info.isSystem) R.string.system else R.string.third_party
        )
        badgeType.setTextColor(activity.resources.getColor(R.color.text_tertiary, activity.theme))
        badgeState.text = buildString {
            append(activity.getString(if (info.enabled) R.string.enabled else R.string.disabled))
            if (info.stopped) append(" · ").append(activity.getString(R.string.filter_stopped))
        }
        val stateColor = when {
            !info.enabled -> R.color.text_tertiary
            info.stopped -> R.color.warning
            else -> R.color.success
        }
        badgeState.setTextColor(activity.resources.getColor(stateColor, activity.theme))
        return view
    }
}
