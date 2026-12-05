package com.example.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_REMINDER_ID = "tabunganku_daily_reminder"
    const val CHANNEL_ALERTS_ID = "tabunganku_financial_alerts"

    const val NOTIFICATION_ID_DAILY_REMINDER = 1001
    const val NOTIFICATION_ID_LOW_BALANCE = 1002
    const val NOTIFICATION_ID_BUDGET_ALERT = 1003
    const val NOTIFICATION_ID_TEST = 1004

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDER_ID,
                "Pengingat Catat Transaksi",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat harian untuk mencatat pengeluaran & pemasukan keuanganmu"
                enableVibration(true)
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                "Peringatan Keuangan",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Peringatan saat saldo menipis atau pengeluaran mendekati batas anggaran"
                enableVibration(true)
            }

            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(alertsChannel)
        }
    }

    private fun createContentIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getActivity(context, 0, intent, flags)
    }

    fun sendDailyReminder(context: Context) {
        try {
            createNotificationChannels(context)
            val builder = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("📝 Jangan lupa catat transaksi hari ini!")
                .setContentText("Luangkan 1 menit untuk mencatat pengeluaran & pemasukan agar keuangan tetap terkontrol.")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Luangkan 1 menit untuk mencatat pengeluaran & pemasukan hari ini. Keuangan yang rapi membuat target tabunganmu lebih cepat tercapai! 🎯")
                )
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(createContentIntent(context))
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DAILY_REMINDER, builder.build())
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }

    fun sendLowBalanceAlert(context: Context, currentBalance: Long, threshold: Long) {
        try {
            createNotificationChannels(context)
            val formattedBalance = Formatters.formatRupiah(currentBalance)
            val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("⚠️ Saldo Sehari-hari Menipis: $formattedBalance")
                .setContentText("Saldo harianmu berada di bawah batas peringatan (${Formatters.formatRupiah(threshold)}).")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Saldo Sehari-hari kamu saat ini tersisa $formattedBalance (di bawah batas ${Formatters.formatRupiah(threshold)}). Periksa pengeluaran atau tambahkan uang mingguan.")
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(createContentIntent(context))
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_LOW_BALANCE, builder.build())
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }

    fun sendBudgetAlert(context: Context, periodLabel: String, currentExpense: Long, budgetAmount: Long) {
        try {
            createNotificationChannels(context)
            val percentage = ((currentExpense.toDouble() / budgetAmount.toDouble()) * 100).toInt()
            val formattedExpense = Formatters.formatRupiah(currentExpense)
            val formattedBudget = Formatters.formatRupiah(budgetAmount)

            val title = if (percentage >= 100) {
                "🚨 Batas Anggaran Terlampaui ($percentage%)"
            } else {
                "⚠️ Pengeluaran Mendekati Batas Anggaran ($percentage%)"
            }

            val text = "Pengeluaran $periodLabel telah mencapai $formattedExpense dari batas $formattedBudget."

            val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(createContentIntent(context))
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BUDGET_ALERT, builder.build())
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }

    fun sendTestNotification(context: Context) {
        try {
            createNotificationChannels(context)
            val builder = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("🔔 Uji Coba Notifikasi Tabunganku")
                .setContentText("Notifikasi berhasil diatur dan siap mengingatkan kamu setiap hari!")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(createContentIntent(context))
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_TEST, builder.build())
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int, enabled: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = DailyReminderReceiver.ACTION_DAILY_REMINDER
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getBroadcast(context, 100, intent, flags)

        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        } catch (e: Exception) {
            // Fallback for newer Android
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } catch (e2: Exception) {
                // ignore
            }
        }
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DAILY_REMINDER = "com.example.action.DAILY_REMINDER"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        NotificationHelper.sendDailyReminder(context)
    }
}
