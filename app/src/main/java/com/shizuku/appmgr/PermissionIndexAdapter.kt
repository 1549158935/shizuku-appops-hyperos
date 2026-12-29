package com.shizuku.appmgr

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

class PermissionIndexAdapter(
    private val activity: Activity,
    private var data: List<PermissionIndexRow>
) : BaseAdapter() {

    private val inflater = LayoutInflater.from(activity)

    fun setData(list: List<PermissionIndexRow>) {
        data = list
        notifyDataSetChanged()
    }

    override fun getCount(): Int = data.size

    override fun getItem(position: Int): PermissionIndexRow = data[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: inflater.inflate(R.layout.row_perm_index, parent, false)
        val name = view.findViewById<TextView>(R.id.permName)
        val meta = view.findViewById<TextView>(R.id.permMeta)
        val count = view.findViewById<TextView>(R.id.permCount)

        val row = data[position]
        name.text = row.name.substringAfterLast('.')
        meta.text = row.name
        count.text = activity.getString(R.string.perm_counts, row.granted, row.total)
        return view
    }
}
