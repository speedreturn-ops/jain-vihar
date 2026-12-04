package com.jainvihar.app.data

import com.jainvihar.app.data.Facility.BHOJANSHALA
import com.jainvihar.app.data.Facility.DHARMSHALA
import com.jainvihar.app.data.Facility.LIBRARY
import com.jainvihar.app.data.Facility.MEDICAL
import com.jainvihar.app.data.Facility.UPASHRAY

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

    /** Two demo Seva requests so the Seva board isn't empty at first launch. */
    fun demoSeva(now: Long = System.currentTimeMillis()): List<SevaRequest> = listOf(
        SevaRequest(
            id = "demo-seva-1", monkId = "demo-a", kind = SevaKind.WATER, place = "Near Sihor road (demo)",
            lat = 21.69, lng = 71.85, neededBy = "Tomorrow morning", note = "Boiled water for the group at the next halt.",
            requester = "Demo user", contactPhone = "0000000000", createdAt = now - 2 * HOUR,
            status = Status.VERIFIED, isSample = true,
        ),
        SevaRequest(
            id = "demo-seva-2", monkId = "demo-b", kind = SevaKind.VIHAR_SEVAK, place = "Mahwa to Shri Mahaveerji (demo)",
            lat = 27.05, lng = 76.93, neededBy = "Next 2 days", note = "A Vihar sevak is needed to walk with the group.",
            requester = "Demo user", contactPhone = "0000000000", createdAt = now - 5 * HOUR,
            status = Status.PENDING, isSample = true,
        ),
    )

    fun create(): AppData {
        val now = System.currentTimeMillis()

        val tirths = listOf(
            Tirth("palitana", "Shatrunjaya (Palitana)", "Palitana", "Gujarat", 21.4835, 71.8100, "Shwetambar",
                "Shatrunjaya hill with its hundreds of temples is among the most revered Shwetambar Tirths. The climb is made on foot in the early morning.",
                listOf(BHOJANSHALA, DHARMSHALA, UPASHRAY, MEDICAL, LIBRARY)),
            Tirth("shikharji", "Sammet Shikharji", "Madhuban, Giridih", "Jharkhand", 23.9617, 86.1361, "Shwetambar & Digambar",
                "Parasnath hill, where 20 of the 24 Tirthankaras attained nirvana. The parikrama of the summit tonks is a long walk, usually started before dawn.",
                listOf(BHOJANSHALA, DHARMSHALA, UPASHRAY, MEDICAL)),
            Tirth("girnar", "Girnar", "Junagadh", "Gujarat", 21.5290, 70.5260, "Shwetambar & Digambar",
                "Sacred mountain associated with Bhagwan Neminath. Temples sit high on the mountain and are reached by a long stairway.",
                listOf(BHOJANSHALA, DHARMSHALA, UPASHRAY)),
            Tirth("ranakpur", "Ranakpur", "Desuri, Pali", "Rajasthan", 25.1158, 73.4728, "Shwetambar",
                "Chaumukha temple of Bhagwan Adinath, famous for its many intricately carved marble pillars.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("dilwara", "Dilwara Temples", "Mount Abu, Sirohi", "Rajasthan", 24.6092, 72.7233, "Shwetambar",
                "Group of marble temples renowned for their delicate carving, set in the hill station of Mount Abu.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("shankheshwar", "Shankheshwar", "Shankheshwar, Patan", "Gujarat", 23.5040, 71.7860, "Shwetambar",
                "Major pilgrimage centre of Shankheshwar Parshvanath, visited by large numbers of yatris throughout the year.",
                listOf(BHOJANSHALA, DHARMSHALA, UPASHRAY)),
            Tirth("taranga", "Taranga", "Kheralu, Mehsana", "Gujarat", 23.9780, 72.7570, "Shwetambar & Digambar",
                "Hill Tirth with the large temple of Bhagwan Ajitnath built in the Solanki era.",
                listOf(BHOJANSHALA, DHARMSHALA)),
            Tirth("shravanabelagola", "Shravanabelagola", "Hassan", "Karnataka", 12.8590, 76.4847, "Digambar",
                "Home of the monolithic statue of Bhagwan Bahubali (Gommateshwara) on Vindhyagiri hill.",
                listOf(BHOJANSHALA, DHARMSHALA, UPASHRAY, LIBRARY)),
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

        // ---- Demo monk groups (labelled as demo) ----
        val demoA = Monk("demo-a", "Demo Group A", "Acharya Shree", "Demo samuday", "Shwetambar", 7, Status.VERIFIED, "Demo", true)
        val demoB = Monk("demo-b", "Demo Group B", "Maharaj Ji", "Demo samuday", "Digambar", 3, Status.VERIFIED, "Demo", true)
        val demoC = Monk("demo-c", "Demo Group C", "Mata Ji", "Demo samuday", "Shwetambar", 5, Status.PENDING, "Demo", true)

        fun s(id: String, m: Monk, lat: Double, lng: Double, place: String, to: String, ago: Long, st: Status, who: String) =
            Sighting(id, m.id, lat, lng, place, to, "", null, who, now - ago, st, if (st == Status.VERIFIED) "Demo admin" else null, true)

        val sightings = listOf(
            // Ahmedabad → Palitana
            s("sa1", demoA, 23.0225, 72.5714, "Ahmedabad (demo)", "Bavla", 6 * DAY, Status.VERIFIED, "Demo user"),
            s("sa2", demoA, 22.8300, 72.3660, "Bavla (demo)", "Bagodara", 5 * DAY, Status.VERIFIED, "Demo user"),
            s("sa3", demoA, 22.6430, 72.2010, "Bagodara (demo)", "Dhandhuka", 4 * DAY, Status.VERIFIED, "Demo user"),
            s("sa4", demoA, 22.3800, 71.9900, "Dhandhuka (demo)", "Vallabhipur", 2 * DAY, Status.VERIFIED, "Demo user"),
            s("sa5", demoA, 21.8880, 71.8790, "Vallabhipur (demo)", "Palitana", 18 * HOUR, Status.VERIFIED, "Demo user"),
            s("sa6", demoA, 21.6900, 71.8500, "Near Sihor road (demo)", "Palitana", 3 * HOUR, Status.PENDING, "Demo user"),
            // Jaipur → Shri Mahaveerji
            s("sb1", demoB, 26.9124, 75.7873, "Jaipur (demo)", "Dausa", 4 * DAY, Status.VERIFIED, "Demo user"),
            s("sb2", demoB, 26.8930, 76.3370, "Dausa (demo)", "Mahwa", 2 * DAY, Status.VERIFIED, "Demo user"),
            s("sb3", demoB, 27.0480, 76.9300, "Mahwa (demo)", "Shri Mahaveerji", 10 * HOUR, Status.VERIFIED, "Demo user"),
            // New, not yet verified
            s("sc1", demoC, 19.2307, 72.8567, "Borivali (demo)", "Bhayandar", 2 * HOUR, Status.PENDING, "Demo user"),
        )

        return AppData(monks = listOf(demoA, demoB, demoC), sightings = sightings, tirths = tirths, seva = demoSeva(now))
    }
}
