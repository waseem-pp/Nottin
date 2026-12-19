package com.nottin.app.data

import java.util.Calendar
import kotlin.math.roundToInt

/** One payment received for a work (money in). */
data class Payment(val amount: Double, val at: Long)

/** One job for a client, e.g. "Poster Design". */
data class Work(
    val id: String,
    val clientId: String,
    val clientName: String,
    val title: String,
    val category: String,
    val amount: Double,                       // total amount to get paid
    val payments: List<Payment> = emptyList(), // money already received
    val finished: Boolean = false,            // work finished / pending
    val description: String = "",
    val dueDate: Long? = null,                // optional
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
) {
    val received: Double get() = payments.sumOf { it.amount }
    val pending: Double get() = (amount - received).coerceAtLeast(0.0)
    val isOverdue: Boolean get() = dueDate != null && pending > 0 && dueDate < startOfToday()

    fun toMap(): Map<String, Any?> = mapOf(
        "clientId" to clientId, "clientName" to clientName, "title" to title, "category" to category,
        "amount" to amount, "payments" to payments.map { mapOf("amount" to it.amount, "at" to it.at) },
        "finished" to finished, "description" to description, "dueDate" to dueDate,
        "createdAt" to createdAt, "completedAt" to completedAt, "updatedAt" to System.currentTimeMillis(),
    )
}

/** A company or person. */
data class Client(val id: String, val name: String, val phone: String = "", val createdAt: Long = System.currentTimeMillis())

/** Money spent (software, internet, ...). */
data class Expense(
    val id: String,
    val category: String,
    val amount: Double,
    val description: String = "",
    val date: Long = System.currentTimeMillis(),
)

/** Admin announcement shown in Notifications. type = general | update | offer | maintenance | thanks */
data class Notice(val id: String, val title: String, val body: String, val type: String, val createdAt: Long)

/** A user who submitted a UPI transaction ID and is waiting for approval (admin screen). */
data class PendingPayment(val uid: String, val name: String, val email: String, val utr: String, val submittedAt: Long)

object WorkCategories {
    val all = listOf("Poster", "Logo", "Banner", "Branding", "Social Post", "UI Design", "Video", "Other")
}

object ExpenseCategories {
    val all = listOf("Software / Tools", "Internet", "Hardware", "Office Supplies", "Marketing", "Travel", "Food", "Other")
}

object NoticeTypes {
    val all = listOf("general" to "General", "update" to "Update", "offer" to "Offer", "maintenance" to "Maintenance", "thanks" to "Thanks")
}

/** Calculations used by Home, Insights, Expenses and Summary. */
object Stats {
    const val DAY = 86_400_000L

    fun earned(works: List<Work>, from: Long, to: Long): Double =
        works.sumOf { w -> w.payments.filter { it.at in from until to }.sumOf { it.amount } }

    fun spent(expenses: List<Expense>, from: Long, to: Long): Double =
        expenses.filter { it.date in from until to }.sumOf { it.amount }

    /** % change, or null when there is nothing to compare with. */
    fun growth(cur: Double, prev: Double): Int? =
        if (prev <= 0.0) null else ((cur - prev) / prev * 100).roundToInt()

    /** Running total of earnings from `from` to `to`, split into `points` steps (for the line chart). */
    fun series(works: List<Work>, from: Long, to: Long, points: Int): List<Float> {
        val step = (to - from) / points
        return (0..points).map { i -> earned(works, from, from + step * i + 1).toFloat() }
    }

    /** Start of a month. 0 = this month, -1 = last month, ... */
    fun monthStart(offset: Int): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.DAY_OF_MONTH, 1); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.MONTH, offset)
        return c.timeInMillis
    }
}

fun startOfToday(): Long {
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}