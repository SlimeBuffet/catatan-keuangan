package id.catatan.keuangan.data

/**
 * Libur nasional + cuti bersama Indonesia 2025–2027, disematkan sebagai data statis.
 *
 * Sumber:
 * - 2025: SKB Menteri Agama No. 1017/2024, Menteri Ketenagakerjaan No. 2/2024,
 *   Menteri PANRB No. 2/2024 (14 Okt 2024); diubah SKB No. 933/2025, No. 1/2025,
 *   No. 3/2025 (7 Agu 2025, tambah cuti bersama 18 Agu 2025).
 *   Diumumkan Kemenko PMK: https://www2.kemenkopmk.go.id/pemerintah-tetapkan-hari-libur-nasional-dan-cuti-bersama-tahun-2025
 * - 2026: SKB Menteri Agama No. 1497/2025, Menteri Ketenagakerjaan No. 2/2025,
 *   Menteri PANRB No. 5/2025 (19 Sep 2025).
 * - 2027: SKB Menteri Agama No. 1205/2026, Menteri Ketenagakerjaan No. 3/2026,
 *   Menteri PANRB No. 2/2026 (15 Sep 2026).
 * Diakses 2026-12-06. Tanggal Idul Fitri / Idul Adha mengikuti sidang isbat
 * Menteri Agama; untuk 2025 dan 2026 tanggal SKB cocok dengan hasil isbat,
 * untuk 2027 masih rencana.
 * Di luar 2025–2027 hanya hari Minggu yang merah.
 */
object Holidays {

    enum class Kind { LIBUR, CUTI_BERSAMA }

    data class Holiday(val date: String, val name: String, val kind: Kind)

    private val list: List<Holiday> = listOf(
        // ---- 2025: 17 libur nasional ----
        Holiday("2025-01-01", "Tahun Baru 2025 Masehi", Kind.LIBUR),
        Holiday("2025-01-27", "Isra Mikraj Nabi Muhammad SAW", Kind.LIBUR),
        Holiday("2025-01-29", "Tahun Baru Imlek 2576 Kongzili", Kind.LIBUR),
        Holiday("2025-03-29", "Hari Suci Nyepi (Tahun Baru Saka 1947)", Kind.LIBUR),
        Holiday("2025-03-31", "Idul Fitri 1446 Hijriah", Kind.LIBUR),
        Holiday("2025-04-01", "Idul Fitri 1446 Hijriah", Kind.LIBUR),
        Holiday("2025-04-18", "Wafat Yesus Kristus", Kind.LIBUR),
        Holiday("2025-04-20", "Kebangkitan Yesus Kristus (Paskah)", Kind.LIBUR),
        Holiday("2025-05-01", "Hari Buruh Internasional", Kind.LIBUR),
        Holiday("2025-05-12", "Hari Raya Waisak 2569 BE", Kind.LIBUR),
        Holiday("2025-05-29", "Kenaikan Yesus Kristus", Kind.LIBUR),
        Holiday("2025-06-01", "Hari Lahir Pancasila", Kind.LIBUR),
        Holiday("2025-06-06", "Idul Adha 1446 Hijriah", Kind.LIBUR),
        Holiday("2025-06-27", "1 Muharam Tahun Baru Islam 1447 Hijriah", Kind.LIBUR),
        Holiday("2025-08-17", "Proklamasi Kemerdekaan", Kind.LIBUR),
        Holiday("2025-09-05", "Maulid Nabi Muhammad SAW", Kind.LIBUR),
        Holiday("2025-12-25", "Kelahiran Yesus Kristus", Kind.LIBUR),
        // ---- 2025: 11 cuti bersama (10 + 18 Agu 2025) ----
        Holiday("2025-01-28", "Tahun Baru Imlek 2576 Kongzili", Kind.CUTI_BERSAMA),
        Holiday("2025-03-28", "Hari Suci Nyepi (Tahun Baru Saka 1947)", Kind.CUTI_BERSAMA),
        Holiday("2025-04-02", "Idul Fitri 1446 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2025-04-03", "Idul Fitri 1446 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2025-04-04", "Idul Fitri 1446 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2025-04-07", "Idul Fitri 1446 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2025-05-13", "Hari Raya Waisak 2569 BE", Kind.CUTI_BERSAMA),
        Holiday("2025-05-30", "Kenaikan Yesus Kristus", Kind.CUTI_BERSAMA),
        Holiday("2025-06-09", "Idul Adha 1446 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2025-08-18", "Proklamasi Kemerdekaan", Kind.CUTI_BERSAMA),
        Holiday("2025-12-26", "Kelahiran Yesus Kristus", Kind.CUTI_BERSAMA),
        // ---- 2026: 17 libur nasional ----
        Holiday("2026-01-01", "Tahun Baru 2026 Masehi", Kind.LIBUR),
        Holiday("2026-01-16", "Isra Mikraj Nabi Muhammad SAW", Kind.LIBUR),
        Holiday("2026-02-17", "Tahun Baru Imlek 2577 Kongzili", Kind.LIBUR),
        Holiday("2026-03-19", "Hari Suci Nyepi (Tahun Baru Saka 1948)", Kind.LIBUR),
        Holiday("2026-03-21", "Idul Fitri 1447 Hijriah", Kind.LIBUR),
        Holiday("2026-03-22", "Idul Fitri 1447 Hijriah", Kind.LIBUR),
        Holiday("2026-04-03", "Wafat Yesus Kristus", Kind.LIBUR),
        Holiday("2026-04-05", "Kebangkitan Yesus Kristus (Paskah)", Kind.LIBUR),
        Holiday("2026-05-01", "Hari Buruh Internasional", Kind.LIBUR),
        Holiday("2026-05-14", "Kenaikan Yesus Kristus", Kind.LIBUR),
        Holiday("2026-05-27", "Idul Adha 1447 Hijriah", Kind.LIBUR),
        Holiday("2026-05-31", "Hari Raya Waisak 2570 BE", Kind.LIBUR),
        Holiday("2026-06-01", "Hari Lahir Pancasila", Kind.LIBUR),
        Holiday("2026-06-16", "1 Muharam Tahun Baru Islam 1448 Hijriah", Kind.LIBUR),
        Holiday("2026-08-17", "Proklamasi Kemerdekaan", Kind.LIBUR),
        Holiday("2026-08-25", "Maulid Nabi Muhammad SAW", Kind.LIBUR),
        Holiday("2026-12-25", "Kelahiran Yesus Kristus", Kind.LIBUR),
        // ---- 2026: 8 cuti bersama ----
        Holiday("2026-02-16", "Tahun Baru Imlek 2577 Kongzili", Kind.CUTI_BERSAMA),
        Holiday("2026-03-18", "Hari Suci Nyepi (Tahun Baru Saka 1948)", Kind.CUTI_BERSAMA),
        Holiday("2026-03-20", "Idul Fitri 1447 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2026-03-23", "Idul Fitri 1447 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2026-03-24", "Idul Fitri 1447 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2026-05-15", "Kenaikan Yesus Kristus", Kind.CUTI_BERSAMA),
        Holiday("2026-05-28", "Idul Adha 1447 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2026-12-24", "Kelahiran Yesus Kristus", Kind.CUTI_BERSAMA),
        // ---- 2027: 18 libur nasional ----
        Holiday("2027-01-01", "Tahun Baru 2027 Masehi", Kind.LIBUR),
        Holiday("2027-01-05", "Isra Mikraj Nabi Muhammad SAW", Kind.LIBUR),
        Holiday("2027-02-06", "Tahun Baru Imlek 2578 Kongzili", Kind.LIBUR),
        Holiday("2027-03-08", "Hari Suci Nyepi (Tahun Baru Saka 1949)", Kind.LIBUR),
        Holiday("2027-03-10", "Idul Fitri 1448 Hijriah", Kind.LIBUR),
        Holiday("2027-03-11", "Idul Fitri 1448 Hijriah", Kind.LIBUR),
        Holiday("2027-03-26", "Wafat Yesus Kristus", Kind.LIBUR),
        Holiday("2027-03-28", "Kebangkitan Yesus Kristus (Paskah)", Kind.LIBUR),
        Holiday("2027-05-01", "Hari Buruh Internasional", Kind.LIBUR),
        Holiday("2027-05-06", "Kenaikan Yesus Kristus", Kind.LIBUR),
        Holiday("2027-05-17", "Idul Adha 1448 Hijriah", Kind.LIBUR),
        Holiday("2027-05-20", "Hari Raya Waisak 2571 BE", Kind.LIBUR),
        Holiday("2027-06-01", "Hari Lahir Pancasila", Kind.LIBUR),
        Holiday("2027-06-06", "1 Muharam Tahun Baru Islam 1449 Hijriah", Kind.LIBUR),
        Holiday("2027-08-15", "Maulid Nabi Muhammad SAW", Kind.LIBUR),
        Holiday("2027-08-17", "Proklamasi Kemerdekaan", Kind.LIBUR),
        Holiday("2027-12-25", "Kelahiran Yesus Kristus", Kind.LIBUR),
        Holiday("2027-12-26", "Isra Mikraj Nabi Muhammad SAW", Kind.LIBUR),
        // ---- 2027: 8 cuti bersama ----
        Holiday("2027-02-05", "Tahun Baru Imlek 2578 Kongzili", Kind.CUTI_BERSAMA),
        Holiday("2027-03-09", "Idul Fitri 1448 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2027-03-12", "Idul Fitri 1448 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2027-03-15", "Idul Fitri 1448 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2027-03-25", "Wafat Yesus Kristus", Kind.CUTI_BERSAMA),
        Holiday("2027-05-18", "Idul Adha 1448 Hijriah", Kind.CUTI_BERSAMA),
        Holiday("2027-05-19", "Hari Raya Waisak 2571 BE", Kind.CUTI_BERSAMA),
        Holiday("2027-12-24", "Kelahiran Yesus Kristus", Kind.CUTI_BERSAMA)
    )

    private val byDate: Map<String, Holiday> = list.associateBy { it.date }

    fun forDate(isoDate: String): Holiday? = byDate[isoDate]

    fun isHoliday(isoDate: String): Boolean = byDate[isoDate]?.kind == Kind.LIBUR

    fun isCutiBersama(isoDate: String): Boolean = byDate[isoDate]?.kind == Kind.CUTI_BERSAMA

    /** Libur di bulan tertentu (YYYY-MM), untuk daftar di bawah kalender. */
    fun forMonth(month: String): List<Holiday> =
        list.filter { it.date.startsWith(month) }.sortedBy { it.date }
}
