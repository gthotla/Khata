package com.example.khata.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.khata.MainActivity
import com.example.khata.R
import com.example.khata.data.DEFAULT_ACCOUNTS
import com.example.khata.data.KhataDb
import com.example.khata.domain.formatPaise
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val EXTRA_OPEN_LEDGER_PHONE = "open_ledger_phone"

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun db(): KhataDb
}

private fun appPendingIntent(context: Context, requestCode: Int, ledgerPhone: String? = null): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (ledgerPhone != null) putExtra(EXTRA_OPEN_LEDGER_PHONE, ledgerPhone)
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun bankIconRes(name: String, type: String): Int {
    val lower = name.lowercase()
    return when {
        lower.contains("sbi") || lower.contains("state bank") -> R.drawable.ic_bank_sbi
        lower.contains("union") || lower.contains("uboi") -> R.drawable.ic_bank_union
        type.equals("CASH", ignoreCase = true) || lower == "cash" -> R.drawable.ic_bank_cash
        else -> R.drawable.ic_bank_generic
    }
}

/** Triggers immediate refresh for all pinned Khata widgets after any data change. */
fun refreshKhataWidgets(context: Context) {
    val appCtx = context.applicationContext
    val mgr = AppWidgetManager.getInstance(appCtx)
    listOf(BalancesWidgetProvider::class.java, TopOwedWidgetProvider::class.java).forEach { cls ->
        val ids = mgr.getAppWidgetIds(ComponentName(appCtx, cls))
        if (ids.isNotEmpty()) {
            val intent = Intent(appCtx, cls).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            appCtx.sendBroadcast(intent)
        }
    }
}

/** Home Screen Widget #1: Account balances (Union Bank, SBI Bank, Cash) + Get/Owe summary. */
class BalancesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java).db()
                if (db.accounts().count() == 0) db.accounts().insertAll(DEFAULT_ACCOUNTS)
                val accounts = db.accounts().getAllOnce()
                val flows = db.entries().accountFlowsInRange(0L, Long.MAX_VALUE).associateBy { it.accountName }
                val peerBalances = db.entries().contactVolumes()
                val toCollect = peerBalances.filter { it.netPaise > 0 }.sumOf { it.netPaise }
                val toPay = peerBalances.filter { it.netPaise < 0 }.sumOf { -it.netPaise }

                val rowIds = listOf(
                    Triple(R.id.acc_row_1, R.id.acc_icon_1, Pair(R.id.acc_name_1, R.id.acc_bal_1)),
                    Triple(R.id.acc_row_2, R.id.acc_icon_2, Pair(R.id.acc_name_2, R.id.acc_bal_2)),
                    Triple(R.id.acc_row_3, R.id.acc_icon_3, Pair(R.id.acc_name_3, R.id.acc_bal_3)),
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_balances)
                    views.setOnClickPendingIntent(R.id.widget_balances_root, appPendingIntent(context, 100))
                    views.setTextViewText(R.id.widget_balances_peer_get, "Get ${formatPaise(toCollect)}")
                    views.setTextViewText(R.id.widget_balances_peer_owe, "Owe ${formatPaise(toPay)}")

                    rowIds.forEachIndexed { idx, (rowId, iconId, textPair) ->
                        val acc = accounts.getOrNull(idx)
                        if (acc == null) {
                            views.setViewVisibility(rowId, View.GONE)
                        } else {
                            val f = flows[acc.name]
                            val bal = acc.openingBalancePaise + (f?.netFlowPaise ?: 0L)
                            views.setViewVisibility(rowId, View.VISIBLE)
                            views.setImageViewResource(iconId, bankIconRes(acc.name, acc.type))
                            views.setTextViewText(textPair.first, acc.name)
                            views.setTextViewText(textPair.second, formatPaise(bal))
                        }
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Home Screen Widget #2: Top 2 largest amounts you owe to others. */
class TopOwedWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java).db()
                val contactMap = db.contacts().getAll().associateBy { it.phoneNorm }
                val owed = db.entries().contactVolumes()
                    .filter { !it.phoneNorm.isNullOrBlank() && it.netPaise < 0 }
                    .sortedByDescending { -it.netPaise }
                val totalOwed = owed.sumOf { -it.netPaise }
                val top2 = owed.take(2)

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_top_owed)
                    views.setOnClickPendingIntent(R.id.widget_owed_root, appPendingIntent(context, 200))
                    views.setTextViewText(R.id.owed_total_pill, formatPaise(totalOwed))

                    if (top2.isEmpty()) {
                        views.setViewVisibility(R.id.owed_empty_text, View.VISIBLE)
                        views.setViewVisibility(R.id.owed_row_1, View.GONE)
                        views.setViewVisibility(R.id.owed_row_2, View.GONE)
                    } else {
                        views.setViewVisibility(R.id.owed_empty_text, View.GONE)
                        val rows = listOf(
                            Triple(R.id.owed_row_1, R.id.owed_name_1, R.id.owed_amt_1),
                            Triple(R.id.owed_row_2, R.id.owed_name_2, R.id.owed_amt_2),
                        )
                        rows.forEachIndexed { idx, (rowId, nameId, amtId) ->
                            val item = top2.getOrNull(idx)
                            if (item == null) {
                                views.setViewVisibility(rowId, View.GONE)
                            } else {
                                val phone = item.phoneNorm.orEmpty()
                                val name = contactMap[phone]?.name ?: phone
                                views.setViewVisibility(rowId, View.VISIBLE)
                                views.setTextViewText(nameId, name)
                                views.setTextViewText(amtId, formatPaise(-item.netPaise))
                                views.setOnClickPendingIntent(
                                    rowId,
                                    appPendingIntent(context, 201 + idx, ledgerPhone = phone)
                                )
                            }
                        }
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
