package com.jainvihar.app.data

import com.jainvihar.app.data.Facility.BHOJANSHALA
import com.jainvihar.app.data.Facility.DHARMSHALA
import com.jainvihar.app.data.Facility.LIBRARY
import com.jainvihar.app.data.Facility.MEDICAL

/**
 * Starting data shown on first launch.
 *
 * - Tirth locations are approximate; facilities/contacts should be confirmed by
 *   the community through "Suggest an update".
 * - Monk groups are clearly-labelled DEMO entries so the map isn't empty. An
 *   admin can remove them from Profile → Remove demo data.
 */
object SeedData {
    /** Built-in sample Tirths shipped by older versions; removed everywhere now. */
    val OLD_TIRTH_IDS = setOf(
        "palitana", "shikharji", "girnar", "ranakpur", "dilwara", "shankheshwar",
        "taranga", "shravanabelagola", "pawapuri", "mahavirji", "hastinapur",
    )

    fun create(): AppData = AppData()
}
