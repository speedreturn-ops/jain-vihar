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
    private const val HOUR = 60L * 60 * 1000
    private const val DAY = 24 * HOUR

    fun create(): AppData {
        val tirths = listOf(
            Tirth("palitana", "Shatrunjaya (Palitana)", "Palitana", "Gujarat", 21.4835, 71.8100, "Shwetambar",
                "Shatrunjaya hill with its hundreds of temples is among the most revered Shwetambar Tirths. The climb is made on foot in the early morning.",
                listOf(BHOJANSHALA, DHARMSHALA, MEDICAL, LIBRARY)),
            Tirth("shikharji", "Sammet Shikharji", "Madhuban, Giridih", "Jharkhand", 23.9617, 86.1361, "Shwetambar & Digambar",
                "Parasnath hill, where 20 of the 24 Tirthankaras attained nirvana. The parikrama of the summit tonks is a long walk, usually started before dawn.",
                listOf(BHOJANSHALA, DHARMSHALA, MEDICAL)),
            Tirth("girnar", "Girnar", "Junagadh", "Gujarat", 21.5290, 70.5260, "Shwetambar & Digambar",
                "Sacred mountain associated with Bhagwan Neminath. Temples sit high on the mountain and are reached by a long stairway.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("ranakpur", "Ranakpur", "Desuri, Pali", "Rajasthan", 25.1158, 73.4728, "Shwetambar",
                "Chaumukha temple of Bhagwan Adinath, famous for its many intricately carved marble pillars.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("dilwara", "Dilwara Temples", "Mount Abu, Sirohi", "Rajasthan", 24.6092, 72.7233, "Shwetambar",
                "Group of marble temples renowned for their delicate carving, set in the hill station of Mount Abu.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("shankheshwar", "Shankheshwar", "Shankheshwar, Patan", "Gujarat", 23.5040, 71.7860, "Shwetambar",
                "Major pilgrimage centre of Shankheshwar Parshvanath, visited by large numbers of yatris throughout the year.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("taranga", "Taranga", "Kheralu, Mehsana", "Gujarat", 23.9780, 72.7570, "Shwetambar & Digambar",
                "Hill Tirth with the large temple of Bhagwan Ajitnath built in the Solanki era.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("shravanabelagola", "Shravanabelagola", "Hassan", "Karnataka", 12.8590, 76.4847, "Digambar",
                "Home of the monolithic statue of Bhagwan Bahubali (Gommateshwara) on Vindhyagiri hill.",
                listOf(BHOJANSHALA, DHARMSHALA, LIBRARY)),
            Tirth("pawapuri", "Pawapuri", "Nalanda", "Bihar", 25.0921, 85.5420, "Shwetambar & Digambar",
                "Place of Bhagwan Mahavir's nirvana. The Jal Mandir stands in the middle of a lotus pond.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("mahavirji", "Shri Mahaveerji", "Hindaun, Karauli", "Rajasthan", 26.6790, 76.9300, "Digambar",
                "Atishaya kshetra of Bhagwan Mahavir, known for its large annual fair.",
                listOf(BHOJANSHALA, DHARMSHALA, MEDICAL)),
            Tirth("hastinapur", "Hastinapur", "Meerut", "Uttar Pradesh", 29.1600, 78.0090, "Shwetambar & Digambar",
                "Ancient Tirth linked to Bhagwan Shantinath, Kunthunath and Arahnath, with several temple complexes.",
                listOf(BHOJANSHALA, DHARMSHALA, LIBRARY)),
        )

        return AppData(tirths = tirths)
    }
}
