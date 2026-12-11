package com.github.meypod.al_azan.main.monthly

/** Lets the Home screen's Sahri-Iftar card open the monthly view already on its "Sahri & Iftar" tab. */
object MonthlyViewLaunchHint {
    @Volatile
    var sahriIftar: Boolean = false

    fun consumeSahriIftar(): Boolean {
        val value = sahriIftar
        sahriIftar = false
        return value
    }
}
