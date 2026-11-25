package com.alfian.kasir

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    "kasir.db",
    null,
    DATABASE_VERSION
) {
    companion object {
        const val DATABASE_VERSION = 10
    }


    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE produk (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kode TEXT UNIQUE,
                nama TEXT NOT NULL,
                kategori TEXT,
                harga_modal INTEGER NOT NULL,
                harga_jual INTEGER NOT NULL,
                stok INTEGER NOT NULL
            )
        """)
        buatTabelTransaksi(db)
        buatTabelHariOperasional(db)
        buatTabelSatuanProduk(db)
        pastikanKolomSnapshot(db)
        buatSatuanDefaultUntukProduk(db)

        // Batasi satu satuan default untuk setiap produk.
        db.execSQL("""
            CREATE UNIQUE INDEX IF NOT EXISTS idx_satuan_satu_default
            ON satuan_produk(produk_id)
            WHERE is_default = 1
        """)
    }

    private fun buatTabelSatuanProduk(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS satuan_produk (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                produk_id INTEGER NOT NULL,
                nama_satuan TEXT NOT NULL,
                konversi_ke_dasar INTEGER NOT NULL
                    CHECK(konversi_ke_dasar > 0),
                harga_jual INTEGER NOT NULL,
                is_default INTEGER NOT NULL DEFAULT 0,
                stok INTEGER NOT NULL DEFAULT 0 CHECK(stok >= 0),
                FOREIGN KEY(produk_id)
                    REFERENCES produk(id) ON DELETE CASCADE,
                UNIQUE(produk_id, nama_satuan)
            )
        """)
        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_satuan_produk_produk
            ON satuan_produk(produk_id)
        """)
    }

    private fun buatSatuanDefaultUntukProduk(db: SQLiteDatabase) {
        db.execSQL("""
            INSERT OR IGNORE INTO satuan_produk
                (produk_id, nama_satuan, konversi_ke_dasar,
                 harga_jual, is_default, stok)
            SELECT id, 'UNIT', 1, harga_jual, 1, stok FROM produk
        """)
    }

    private fun buatTabelHariOperasional(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS hari_operasional (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                tanggal_mulai INTEGER NOT NULL UNIQUE,
                tanggal_selesai INTEGER NOT NULL,
                status TEXT NOT NULL CHECK(status IN ('AKTIF', 'ARSIP'))
            )
        """)
        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_hari_operasional_status
            ON hari_operasional(status)
        """)
    }

    private fun buatTabelTransaksi(db: SQLiteDatabase) {

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nomor TEXT UNIQUE,
                tanggal INTEGER NOT NULL,
                total INTEGER NOT NULL,
                diskon INTEGER NOT NULL DEFAULT 0,
                bayar INTEGER NOT NULL,
                kembalian INTEGER NOT NULL,
                status TEXT NOT NULL DEFAULT 'SELESAI',
                hari_operasional_id INTEGER
            )
        """)

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS detail_transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                transaksi_id INTEGER NOT NULL,
                produk_id INTEGER,
                nama_produk TEXT NOT NULL,
                harga_modal INTEGER NOT NULL,
                harga_jual INTEGER NOT NULL,
                jumlah INTEGER NOT NULL,
                subtotal INTEGER NOT NULL,
                keuntungan INTEGER NOT NULL,
                jumlah_retur INTEGER NOT NULL DEFAULT 0,
                satuan_id INTEGER,
                FOREIGN KEY(transaksi_id)
                    REFERENCES transaksi(id),
                FOREIGN KEY(produk_id)
                    REFERENCES produk(id) ON DELETE SET NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS mutasi_stok (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                produk_id INTEGER,
                tanggal INTEGER NOT NULL,
                jenis TEXT NOT NULL,
                jumlah INTEGER NOT NULL,
                keterangan TEXT,
                transaksi_id INTEGER,
                satuan_id INTEGER,
                nama_produk TEXT,
                nama_satuan TEXT,
                FOREIGN KEY(produk_id)
                    REFERENCES produk(id) ON DELETE SET NULL,
                FOREIGN KEY(transaksi_id)
                    REFERENCES transaksi(id) ON DELETE SET NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS retur_transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                transaksi_id INTEGER NOT NULL,
                detail_id INTEGER NOT NULL,
                tanggal INTEGER NOT NULL,
                jumlah INTEGER NOT NULL,
                alasan TEXT,
                total_refund INTEGER NOT NULL,
                kondisi_barang TEXT NOT NULL DEFAULT 'TIDAK_DIKETAHUI',
                refund_dibayar INTEGER NOT NULL DEFAULT 0,
                diskon_dialokasikan INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(transaksi_id)
                    REFERENCES transaksi(id),
                FOREIGN KEY(detail_id)
                    REFERENCES detail_transaksi(id)
            )
        """)

        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_transaksi_tanggal
            ON transaksi(tanggal)
        """)

        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_detail_transaksi
            ON detail_transaksi(transaksi_id)
        """)

        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_mutasi_produk
            ON mutasi_stok(produk_id)
        """)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            buatTabelTransaksi(db)
        }

        if (oldVersion < 3) {
            buatTabelSatuanProduk(db)
            pastikanKolomSnapshot(db)
            db.execSQL("""
                UPDATE detail_transaksi
                SET jumlah_dasar = jumlah
                WHERE jumlah_dasar = 0
            """)
            buatSatuanDefaultUntukProduk(db)
        }

        if (oldVersion < 4) {
            if (!kolomAda(db, "satuan_produk", "stok")) {
                db.execSQL(
                    "ALTER TABLE satuan_produk " +
                    "ADD COLUMN stok INTEGER NOT NULL DEFAULT 0"
                )
            }
            db.execSQL("""
                UPDATE satuan_produk
                SET stok = (
                    SELECT produk.stok
                    FROM produk
                    WHERE produk.id = satuan_produk.produk_id
                )
                WHERE is_default = 1
            """)
        }

        if (oldVersion < 5) {
            if (!kolomAda(db, "detail_transaksi", "satuan_id")) {
                db.execSQL(
                    "ALTER TABLE detail_transaksi ADD COLUMN satuan_id INTEGER"
                )
            }

            if (!kolomAda(db, "mutasi_stok", "satuan_id")) {
                db.execSQL(
                    "ALTER TABLE mutasi_stok ADD COLUMN satuan_id INTEGER"
                )
            }
        }

        if (oldVersion < 6) {
            if (!kolomAda(db, "transaksi", "hari_operasional_id")) {
                db.execSQL(
                    "ALTER TABLE transaksi ADD COLUMN hari_operasional_id INTEGER"
                )
            }
            buatTabelHariOperasional(db)
        }

        if (oldVersion < 7) {
            if (!kolomAda(db, "transaksi", "diskon")) {
                db.execSQL(
                    "ALTER TABLE transaksi ADD COLUMN diskon INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        if (oldVersion < 8) {
            if (!kolomAda(db, "mutasi_stok", "nama_produk")) {
                db.execSQL("ALTER TABLE mutasi_stok ADD COLUMN nama_produk TEXT")
            }

            if (!kolomAda(db, "mutasi_stok", "nama_satuan")) {
                db.execSQL("ALTER TABLE mutasi_stok ADD COLUMN nama_satuan TEXT")
            }

            if (!kolomAda(db, "retur_transaksi", "kondisi_barang")) {
                db.execSQL(
                    "ALTER TABLE retur_transaksi ADD COLUMN " +
                    "kondisi_barang TEXT NOT NULL DEFAULT 'TIDAK_DIKETAHUI'"
                )
            }

            if (!kolomAda(db, "retur_transaksi", "refund_dibayar")) {
                db.execSQL(
                    "ALTER TABLE retur_transaksi ADD COLUMN " +
                    "refund_dibayar INTEGER NOT NULL DEFAULT 0"
                )
            }

            db.execSQL("""
                UPDATE mutasi_stok
                SET nama_produk = (
                    SELECT nama FROM produk
                    WHERE produk.id = mutasi_stok.produk_id
                )
                WHERE nama_produk IS NULL AND produk_id IS NOT NULL
            """)

            db.execSQL("""
                UPDATE mutasi_stok
                SET nama_satuan = (
                    SELECT nama_satuan FROM satuan_produk
                    WHERE satuan_produk.id = mutasi_stok.satuan_id
                )
                WHERE nama_satuan IS NULL AND satuan_id IS NOT NULL
            """)
        }

        if (oldVersion < 9) {
            // Pastikan setiap produk memiliki setidaknya satu satuan.
            buatSatuanDefaultUntukProduk(db)

            // Jika terdapat beberapa default, pertahankan ID terkecil.
            db.execSQL("""
                UPDATE satuan_produk
                SET is_default = 0
                WHERE is_default = 1
                AND id NOT IN (
                    SELECT MIN(id)
                    FROM satuan_produk
                    WHERE is_default = 1
                    GROUP BY produk_id
                )
            """)

            // Jika belum ada default, pilih satuan dengan ID terkecil.
            db.execSQL("""
                UPDATE satuan_produk
                SET is_default = 1
                WHERE id IN (
                    SELECT MIN(s.id)
                    FROM satuan_produk s
                    WHERE NOT EXISTS (
                        SELECT 1
                        FROM satuan_produk d
                        WHERE d.produk_id = s.produk_id
                        AND d.is_default = 1
                    )
                    GROUP BY s.produk_id
                )
            """)

            // Cegah satu produk memiliki lebih dari satu satuan default.
            db.execSQL("""
                CREATE UNIQUE INDEX IF NOT EXISTS idx_satuan_satu_default
                ON satuan_produk(produk_id)
                WHERE is_default = 1
            """)
        }

        if (oldVersion < 10) {
            if (!kolomAda(db, "retur_transaksi", "diskon_dialokasikan")) {
                db.execSQL(
                    "ALTER TABLE retur_transaksi ADD COLUMN " +
                    "diskon_dialokasikan INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }

    private fun kolomAda(
        db: SQLiteDatabase,
        tabel: String,
        kolom: String
    ): Boolean {
        var ada = false
        db.rawQuery("PRAGMA table_info($tabel)", null).use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == kolom) ada = true
            }
        }
        return ada
    }

    private fun pastikanKolomSnapshot(db: SQLiteDatabase) {
        if (!kolomAda(db, "detail_transaksi", "nama_satuan")) {
            db.execSQL(
                "ALTER TABLE detail_transaksi ADD COLUMN " +
                "nama_satuan TEXT NOT NULL DEFAULT 'UNIT'"
            )
        }
        if (!kolomAda(db, "detail_transaksi", "faktor_konversi")) {
            db.execSQL(
                "ALTER TABLE detail_transaksi ADD COLUMN " +
                "faktor_konversi INTEGER NOT NULL DEFAULT 1"
            )
        }
        if (!kolomAda(db, "detail_transaksi", "jumlah_dasar")) {
            db.execSQL(
                "ALTER TABLE detail_transaksi ADD COLUMN " +
                "jumlah_dasar INTEGER NOT NULL DEFAULT 0"
            )
        }
    }

    fun tambahProduk(
        kode: String,
        nama: String,
        kategori: String,
        hargaModal: Long,
        hargaJual: Long,
        stok: Int
    ): Long {
        require(nama.isNotBlank()) { "Nama produk tidak boleh kosong." }
        require(hargaModal >= 0) { "Harga modal tidak boleh negatif." }
        require(hargaJual >= 0) { "Harga jual tidak boleh negatif." }
        require(stok >= 0) { "Stok tidak boleh negatif." }

        val data = ContentValues().apply {
            put("kode", kode.trim().ifBlank { null })
            put("nama", nama.trim())
            put("kategori", kategori.trim())
            put("harga_modal", hargaModal)
            put("harga_jual", hargaJual)
            put("stok", stok)
        }

        val db = writableDatabase
        db.beginTransaction()
        try {
            val produkId = db.insert("produk", null, data)
            if (produkId == -1L) return -1L

            val satuan = ContentValues().apply {
                put("produk_id", produkId)
                put("nama_satuan", "UNIT")
                put("konversi_ke_dasar", 1)
                put("harga_jual", hargaJual)
                put("is_default", 1)
                put("stok", stok)
            }

            val satuanId = db.insertOrThrow("satuan_produk", null, satuan)

            if (stok > 0) {
                val mutasi = ContentValues().apply {
                    put("produk_id", produkId)
                    put("tanggal", System.currentTimeMillis())
                    put("jenis", "MASUK")
                    put("jumlah", stok)
                    put("keterangan", "Stok awal")
                    put("satuan_id", satuanId)
                    put("nama_produk", nama.trim())
                    put("nama_satuan", "UNIT")
                }
                db.insertOrThrow("mutasi_stok", null, mutasi)
            }

            db.setTransactionSuccessful()
            return produkId
        } finally {
            db.endTransaction()
        }
    }

    fun ambilSemuaProduk(): List<ProdukDatabase> {
        val hasil = mutableListOf<ProdukDatabase>()

        val cursor = readableDatabase.rawQuery(
            "SELECT * FROM produk ORDER BY nama ASC",
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                hasil.add(
                    ProdukDatabase(
                        id = it.getInt(0),
                        kode = it.getString(1) ?: "",
                        nama = it.getString(2),
                        kategori = it.getString(3) ?: "",
                        hargaModal = it.getLong(4),
                        hargaJual = it.getLong(5),
                        stok = it.getInt(6)
                    )
                )
            }
        }

        return hasil
    }


    fun siapkanHariOperasional(
        jamReset: Int,
        menitReset: Int,
        sekarang: Long = System.currentTimeMillis()
    ): Long {
        val jam = jamReset.coerceIn(0, 23)
        val menit = menitReset.coerceIn(0, 59)

        fun awalHari(waktu: Long): Long {
            val kalender = java.util.Calendar.getInstance()
            kalender.timeInMillis = waktu
            kalender.set(java.util.Calendar.HOUR_OF_DAY, jam)
            kalender.set(java.util.Calendar.MINUTE, menit)
            kalender.set(java.util.Calendar.SECOND, 0)
            kalender.set(java.util.Calendar.MILLISECOND, 0)

            if (waktu < kalender.timeInMillis) {
                kalender.add(java.util.Calendar.DAY_OF_MONTH, -1)
            }

            return kalender.timeInMillis
        }

        fun resetBerikutnya(waktu: Long): Long {
            val kalender = java.util.Calendar.getInstance()
            kalender.timeInMillis = waktu
            kalender.set(java.util.Calendar.HOUR_OF_DAY, jam)
            kalender.set(java.util.Calendar.MINUTE, menit)
            kalender.set(java.util.Calendar.SECOND, 0)
            kalender.set(java.util.Calendar.MILLISECOND, 0)

            if (kalender.timeInMillis <= waktu) {
                kalender.add(java.util.Calendar.DAY_OF_MONTH, 1)
            }

            return kalender.timeInMillis
        }

        val db = writableDatabase
        db.beginTransaction()

        try {
            var idAktif = -1L

            db.rawQuery(
                """
                SELECT id
                FROM hari_operasional
                WHERE tanggal_mulai <= ?
                  AND tanggal_selesai > ?
                ORDER BY tanggal_mulai DESC
                LIMIT 1
                """.trimIndent(),
                arrayOf(sekarang.toString(), sekarang.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    idAktif = cursor.getLong(0)
                }
            }

            if (idAktif == -1L) {
                val jumlahHari = db.rawQuery(
                    "SELECT COUNT(*) FROM hari_operasional",
                    null
                ).use { cursor ->
                    cursor.moveToFirst()
                    cursor.getInt(0)
                }

                if (jumlahHari == 0) {
                    val transaksiPertama = db.rawQuery(
                        "SELECT MIN(tanggal) FROM transaksi",
                        null
                    ).use { cursor ->
                        if (cursor.moveToFirst() && !cursor.isNull(0)) {
                            minOf(cursor.getLong(0), sekarang)
                        } else {
                            sekarang
                        }
                    }

                    var mulai = awalHari(transaksiPertama)

                    while (mulai <= sekarang) {
                        val selesai = resetBerikutnya(mulai)
                        check(selesai > mulai) {
                            "Rentang hari operasional tidak valid. Data tidak diubah."
                        }
                        val nilai = ContentValues().apply {
                            put("tanggal_mulai", mulai)
                            put("tanggal_selesai", selesai)
                            put(
                                "status",
                                if (selesai <= sekarang) "ARSIP" else "AKTIF"
                            )
                        }

                        val id = db.insert("hari_operasional", null, nilai)
                        check(id != -1L) {
                            "Gagal membuat hari operasional awal"
                        }

                        if (selesai > sekarang) {
                            idAktif = id
                        }

                        mulai = selesai
                    }
                } else {
                    val akhirTerakhir = db.rawQuery(
                        """
                        SELECT tanggal_selesai
                        FROM hari_operasional
                        ORDER BY tanggal_selesai DESC
                        LIMIT 1
                        """.trimIndent(),
                        null
                    ).use { cursor ->
                        check(cursor.moveToFirst()) {
                            "Data hari operasional tidak ditemukan"
                        }
                        cursor.getLong(0)
                    }

                    check(sekarang >= akhirTerakhir) {
                        "Rentang hari operasional tidak konsisten. Data tidak diubah."
                    }

                    var mulai = akhirTerakhir

                    while (mulai <= sekarang) {
                        val selesai = resetBerikutnya(mulai)
                        check(selesai > mulai) {
                            "Rentang hari operasional tidak valid. Data tidak diubah."
                        }
                        val nilai = ContentValues().apply {
                            put("tanggal_mulai", mulai)
                            put("tanggal_selesai", selesai)
                            put(
                                "status",
                                if (selesai <= sekarang) "ARSIP" else "AKTIF"
                            )
                        }

                        val id = db.insert("hari_operasional", null, nilai)
                        check(id != -1L) {
                            "Gagal membuat hari operasional berikutnya"
                        }

                        if (selesai > sekarang) {
                            idAktif = id
                        }

                        mulai = selesai
                    }
                }
            }

            check(idAktif != -1L) {
                "Hari operasional aktif gagal dibuat"
            }

            val transaksiBelumTerhubung = mutableListOf<Pair<Long, Long>>()

            db.rawQuery(
                """
                SELECT id, tanggal
                FROM transaksi
                WHERE hari_operasional_id IS NULL
                """.trimIndent(),
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    transaksiBelumTerhubung.add(
                        cursor.getLong(0) to cursor.getLong(1)
                    )
                }
            }

            transaksiBelumTerhubung.forEach { (transaksiId, tanggal) ->
                val hariId = db.rawQuery(
                    """
                    SELECT id
                    FROM hari_operasional
                    WHERE tanggal_mulai <= ?
                      AND tanggal_selesai > ?
                    ORDER BY tanggal_mulai DESC
                    LIMIT 1
                    """.trimIndent(),
                    arrayOf(tanggal.toString(), tanggal.toString())
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else -1L
                }

                check(hariId != -1L) {
                    "Tanggal transaksi $transaksiId tidak memiliki hari operasional. Data tidak diubah."
                }

                val nilai = ContentValues().apply {
                    put("hari_operasional_id", hariId)
                }

                val berubah = db.update(
                    "transaksi",
                    nilai,
                    "id = ? AND hari_operasional_id IS NULL",
                    arrayOf(transaksiId.toString())
                )

                check(berubah == 1) {
                    "Gagal menghubungkan transaksi ke hari operasional"
                }
            }

            db.execSQL(
                "UPDATE hari_operasional SET status = 'ARSIP' WHERE id <> ?",
                arrayOf(idAktif)
            )

            db.execSQL(
                "UPDATE hari_operasional SET status = 'AKTIF' WHERE id = ?",
                arrayOf(idAktif)
            )

            db.setTransactionSuccessful()
            return idAktif
        } finally {
            db.endTransaction()
        }
    }

    fun ambilSemuaHariOperasional(): List<HariOperasionalDatabase> {
        val daftar = mutableListOf<HariOperasionalDatabase>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT id, tanggal_mulai, tanggal_selesai, status
            FROM hari_operasional
            ORDER BY tanggal_mulai DESC
            """.trimIndent(),
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                daftar.add(
                    HariOperasionalDatabase(
                        id = it.getLong(0),
                        tanggalMulai = it.getLong(1),
                        tanggalSelesai = it.getLong(2),
                        status = it.getString(3) ?: "ARSIP"
                    )
                )
            }
        }

        return daftar
    }

    fun prosesTransaksi(
        items: List<ItemKeranjang>,
        bayar: Long,
        hariOperasionalId: Long,
        diskon: Long = 0
    ): HasilCheckout {
        if (items.isEmpty()) {
            return HasilCheckout(false, pesan = "Keranjang masih kosong")
        }

        if (items.any { it.jumlah <= 0 }) {
            return HasilCheckout(false, pesan = "Jumlah produk tidak valid")
        }

        val jumlahUnik = items.distinctBy {
            it.produkId to it.satuanId
        }.size

        if (jumlahUnik != items.size) {
            return HasilCheckout(
                false,
                pesan = "Satuan produk yang sama terduplikasi dalam keranjang"
            )
        }

        val db = writableDatabase
        db.beginTransaction()

        try {
            data class Snapshot(
                val produkId: Int,
                val nama: String,
                val modal: Long,
                val jual: Long,
                val satuanId: Int,
                val namaSatuan: String,
                val faktor: Int,
                val stok: Int,
                val default: Boolean,
                val jumlah: Int
            )

            val daftar = mutableListOf<Snapshot>()
            var total = 0L

            for (item in items) {
                val sql = if (item.satuanId == null) {
                    """
                    SELECT p.id, p.nama, p.harga_modal,
                           s.id, s.nama_satuan, s.konversi_ke_dasar,
                           s.harga_jual, s.stok, s.is_default
                    FROM produk p
                    JOIN satuan_produk s ON s.produk_id = p.id
                    WHERE p.id = ? AND s.is_default = 1
                    """.trimIndent()
                } else {
                    """
                    SELECT p.id, p.nama, p.harga_modal,
                           s.id, s.nama_satuan, s.konversi_ke_dasar,
                           s.harga_jual, s.stok, s.is_default
                    FROM produk p
                    JOIN satuan_produk s ON s.produk_id = p.id
                    WHERE p.id = ? AND s.id = ?
                    """.trimIndent()
                }

                val args = if (item.satuanId == null) {
                    arrayOf(item.produkId.toString())
                } else {
                    arrayOf(item.produkId.toString(), item.satuanId.toString())
                }

                val c = db.rawQuery(sql, args)

                val produk = c.use {
                    if (!it.moveToFirst()) {
                        throw IllegalArgumentException(
                            "Produk atau satuan tidak ditemukan"
                        )
                    }

                    val faktor = it.getInt(5)
                    if (faktor <= 0) {
                        throw IllegalArgumentException("Faktor satuan tidak valid")
                    }

                    Snapshot(
                        produkId = it.getInt(0),
                        nama = it.getString(1),
                        modal = Math.multiplyExact(
                            it.getLong(2),
                            faktor.toLong()
                        ),
                        satuanId = it.getInt(3),
                        namaSatuan = it.getString(4),
                        faktor = faktor,
                        jual = it.getLong(6),
                        stok = it.getInt(7),
                        default = it.getInt(8) == 1,
                        jumlah = item.jumlah
                    )
                }

                if (produk.stok < item.jumlah) {
                    throw IllegalArgumentException(
                        "Stok ${produk.nama} (${produk.namaSatuan}) tidak mencukupi"
                    )
                }

                val subtotal = Math.multiplyExact(
                    produk.jual,
                    item.jumlah.toLong()
                )
                total = Math.addExact(total, subtotal)
                daftar.add(produk)
            }

            if (diskon < 0 || diskon > total) {
                throw IllegalArgumentException("Diskon tidak valid")
            }

            val subtotal = total
            total = subtotal - diskon

            if (bayar < 0 || (bayar > 0 && bayar < total)) {
                throw IllegalArgumentException("Uang pembayaran kurang")
            }

            val kembalian = if (bayar == 0L) 0L else bayar - total
            val sekarang = System.currentTimeMillis()
            val nomor = "KS" + java.util.UUID.randomUUID()
                .toString().replace("-", "").take(12).uppercase()

            val transaksi = ContentValues().apply {
                put("nomor", nomor)
                put("tanggal", sekarang)
                put("total", total)
                put("diskon", diskon)
                put("bayar", bayar)
                put("kembalian", kembalian)
                put("status", "SELESAI")
                put("hari_operasional_id", hariOperasionalId)
            }

            val transaksiId = db.insert("transaksi", null, transaksi)
            if (transaksiId == -1L) {
                throw IllegalStateException("Gagal menyimpan transaksi")
            }

            for (produk in daftar) {
                val subtotal = Math.multiplyExact(
                    produk.jual,
                    produk.jumlah.toLong()
                )
                val keuntungan = Math.multiplyExact(
                    produk.jual - produk.modal,
                    produk.jumlah.toLong()
                )
                val jumlahDasar = Math.multiplyExact(
                    produk.jumlah,
                    produk.faktor
                )

                val detail = ContentValues().apply {
                    put("transaksi_id", transaksiId)
                    put("produk_id", produk.produkId)
                    put("nama_produk", produk.nama)
                    put("harga_modal", produk.modal)
                    put("harga_jual", produk.jual)
                    put("jumlah", produk.jumlah)
                    put("subtotal", subtotal)
                    put("keuntungan", keuntungan)
                    put("nama_satuan", produk.namaSatuan)
                    put("faktor_konversi", produk.faktor)
                    put("jumlah_dasar", jumlahDasar)
                    put("satuan_id", produk.satuanId)
                }

                if (db.insert("detail_transaksi", null, detail) == -1L) {
                    throw IllegalStateException("Gagal menyimpan detail transaksi")
                }

                val stokBaru = produk.stok - produk.jumlah
                val stokDiubah = ContentValues().apply {
                    put("stok", stokBaru)
                }

                val berubah = db.update(
                    "satuan_produk",
                    stokDiubah,
                    "id = ? AND stok >= ?",
                    arrayOf(
                        produk.satuanId.toString(),
                        produk.jumlah.toString()
                    )
                )

                if (berubah != 1) {
                    throw IllegalStateException(
                        "Gagal memperbarui stok ${produk.namaSatuan} ${produk.nama}"
                    )
                }

                if (produk.default) {
                    val stokProduk = ContentValues().apply {
                        put("stok", stokBaru)
                    }
                    db.update(
                        "produk",
                        stokProduk,
                        "id = ?",
                        arrayOf(produk.produkId.toString())
                    )
                }

                val mutasi = ContentValues().apply {
                    put("produk_id", produk.produkId)
                    put("tanggal", sekarang)
                    put("jenis", "KELUAR")
                    put("jumlah", produk.jumlah)
                    put("keterangan", "Penjualan $nomor (${produk.namaSatuan})")
                    put("transaksi_id", transaksiId)
                    put("satuan_id", produk.satuanId)
                    put("nama_produk", produk.nama)
                    put("nama_satuan", produk.namaSatuan)
                }

                if (db.insert("mutasi_stok", null, mutasi) == -1L) {
                    throw IllegalStateException("Gagal mencatat mutasi stok")
                }
            }

            db.setTransactionSuccessful()

            return HasilCheckout(
                berhasil = true,
                transaksiId = transaksiId,
                total = total,
                kembalian = kembalian,
                pesan = "Transaksi berhasil"
            )
        } catch (e: Exception) {
            return HasilCheckout(
                berhasil = false,
                pesan = e.message ?: "Transaksi gagal"
            )
        } finally {
            db.endTransaction()
        }
    }

    fun ambilSemuaTransaksi(): List<TransaksiDatabase> {
        val daftar = mutableListOf<TransaksiDatabase>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT id, nomor, tanggal, total, diskon, bayar, kembalian, status, hari_operasional_id
            FROM transaksi
            ORDER BY tanggal DESC
            """.trimIndent(),
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                daftar.add(
                    TransaksiDatabase(
                        id = it.getInt(0),
                        nomor = it.getString(1) ?: "",
                        tanggal = it.getLong(2),
                        total = it.getLong(3),
                        diskon = it.getLong(4),
                        bayar = it.getLong(5),
                        kembalian = it.getLong(6),
                        status = it.getString(7) ?: "",
                        hariOperasionalId = if (it.isNull(8)) null else it.getLong(8)
                    )
                )
            }
        }

        return daftar
    }

    fun ambilDetailTransaksi(transaksiId: Int): List<DetailTransaksiDatabase> {
        val daftar = mutableListOf<DetailTransaksiDatabase>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT id, produk_id, nama_produk, harga_modal, harga_jual,
                   jumlah, subtotal, keuntungan, jumlah_retur,
                   nama_satuan, faktor_konversi, jumlah_dasar, satuan_id
            FROM detail_transaksi
            WHERE transaksi_id = ?
            ORDER BY id ASC
            """.trimIndent(),
            arrayOf(transaksiId.toString())
        )

        cursor.use {
            while (it.moveToNext()) {
                daftar.add(
                    DetailTransaksiDatabase(
                        id = it.getInt(0),
                        produkId = if (it.isNull(1)) null else it.getInt(1),
                        namaProduk = it.getString(2),
                        hargaModal = it.getLong(3),
                        hargaJual = it.getLong(4),
                        jumlah = it.getInt(5),
                        subtotal = it.getLong(6),
                        keuntungan = it.getLong(7),
                        jumlahRetur = it.getInt(8),
                        namaSatuan = it.getString(9) ?: "UNIT",
                        faktorKonversi = it.getInt(10),
                        jumlahDasar = it.getInt(11),
                        satuanId = if (it.isNull(12)) null else it.getInt(12)
                    )
                )
            }
        }

        return daftar
    }

    fun ambilReturTransaksi(transaksiId: Int): List<ReturTransaksiDatabase> {
        val daftar = mutableListOf<ReturTransaksiDatabase>()
        readableDatabase.rawQuery(
            """
            SELECT detail_id, jumlah, kondisi_barang, total_refund,
                   diskon_dialokasikan
            FROM retur_transaksi
            WHERE transaksi_id = ?
            ORDER BY tanggal ASC, id ASC
            """.trimIndent(),
            arrayOf(transaksiId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                daftar.add(
                    ReturTransaksiDatabase(
                        detailId = cursor.getInt(0),
                        jumlah = cursor.getInt(1),
                        kondisiBarang = cursor.getString(2) ?: "TIDAK_DIKETAHUI",
                        totalRefund = cursor.getLong(3),
                        diskonDialokasikan = cursor.getLong(4)
                    )
                )
            }
        }
        return daftar
    }

    fun ubahProduk(
        id: Int,
        kode: String,
        nama: String,
        kategori: String,
        hargaModal: Long,
        hargaJual: Long,
        stok: Int
    ): Int {
        require(nama.isNotBlank()) { "Nama produk tidak boleh kosong." }
        require(hargaModal >= 0) { "Harga modal tidak boleh negatif." }
        require(hargaJual >= 0) { "Harga jual tidak boleh negatif." }
        require(stok >= 0) { "Stok tidak boleh negatif." }

        val data = ContentValues().apply {
            put("kode", kode.trim().ifBlank { null })
            put("nama", nama.trim())
            put("kategori", kategori.trim())
            put("harga_modal", hargaModal)
            put("harga_jual", hargaJual)
            put("stok", stok)
        }

        val db = writableDatabase
        db.beginTransaction()
        try {
            var stokLama = 0
            var satuanId: Long? = null
            var namaSatuan: String? = null
            var produkDitemukan = false

            db.rawQuery(
                "SELECT stok FROM produk WHERE id = ?",
                arrayOf(id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    produkDitemukan = true
                    stokLama = cursor.getInt(0)
                }
            }

            if (!produkDitemukan) return 0

            db.rawQuery(
                "SELECT id, nama_satuan FROM satuan_produk WHERE produk_id = ? AND is_default = 1",
                arrayOf(id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    satuanId = cursor.getLong(0)
                    namaSatuan = cursor.getString(1)
                }
            }

            val jumlahDiubah = db.update(
                "produk",
                data,
                "id = ?",
                arrayOf(id.toString())
            )

            if (jumlahDiubah > 0) {
                if (satuanId == null) {
                    throw IllegalStateException("Satuan default produk tidak ditemukan.")
                }

                val hargaSatuan = ContentValues().apply {
                    put("harga_jual", hargaJual)
                    put("stok", stok)
                }
                val satuanDiperbarui = db.update(
                    "satuan_produk",
                    hargaSatuan,
                    "id = ? AND produk_id = ? AND is_default = 1",
                    arrayOf(satuanId.toString(), id.toString())
                )

                if (satuanDiperbarui != 1) {
                    throw IllegalStateException("Gagal menyinkronkan satuan default.")
                }

                val selisih = stok - stokLama
                if (selisih != 0) {
                    val mutasi = ContentValues().apply {
                        put("produk_id", id)
                        put("tanggal", System.currentTimeMillis())
                        put("jenis", if (selisih > 0) "MASUK" else "KELUAR")
                        put("jumlah", kotlin.math.abs(selisih))
                        put("keterangan", "Penyesuaian stok melalui edit produk")
                        satuanId?.let { put("satuan_id", it) }
                        put("nama_produk", nama.trim())
                        namaSatuan?.let { put("nama_satuan", it) }
                    }
                    db.insertOrThrow("mutasi_stok", null, mutasi)
                }
            }

            db.setTransactionSuccessful()
            return jumlahDiubah
        } finally {
            db.endTransaction()
        }
    }

    fun ambilSemuaSatuanProduk(produkId: Int): List<SatuanProdukDatabase> {
        val hasil = mutableListOf<SatuanProdukDatabase>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT id, produk_id, nama_satuan, konversi_ke_dasar, harga_jual, is_default, stok
            FROM satuan_produk
            WHERE produk_id = ?
            ORDER BY is_default DESC, id ASC
            """.trimIndent(),
            arrayOf(produkId.toString())
        )

        cursor.use {
            while (it.moveToNext()) {
                hasil.add(
                    SatuanProdukDatabase(
                        id = it.getInt(0),
                        produkId = it.getInt(1),
                        namaSatuan = it.getString(2),
                        konversiKeDasar = it.getInt(3),
                        hargaJual = it.getLong(4),
                        isDefault = it.getInt(5) == 1,
                        stok = it.getInt(6)
                    )
                )
            }
        }

        return hasil
    }

    fun tambahSatuanProduk(
        produkId: Int,
        namaSatuan: String,
        konversiKeDasar: Int,
        hargaJual: Long,
        isDefault: Boolean = false,
        stok: Int = 0
    ): Long {
        require(namaSatuan.isNotBlank()) { "Nama satuan tidak boleh kosong." }
        require(konversiKeDasar > 0) { "Konversi harus lebih dari 0." }
        require(hargaJual >= 0) { "Harga jual tidak boleh negatif." }
        require(stok >= 0) { "Stok tidak boleh negatif." }

        val db = writableDatabase
        db.beginTransaction()
        try {
            val namaProduk = db.rawQuery(
                "SELECT nama FROM produk WHERE id = ?",
                arrayOf(produkId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: throw IllegalArgumentException("Produk tidak ditemukan.")

            if (isDefault) {
                val nonaktifkanDefaultLama = ContentValues().apply {
                    put("is_default", 0)
                }

                db.update(
                    "satuan_produk",
                    nonaktifkanDefaultLama,
                    "produk_id = ? AND is_default = 1",
                    arrayOf(produkId.toString())
                )
            }

            val data = ContentValues().apply {
                put("produk_id", produkId)
                put("nama_satuan", namaSatuan.trim())
                put("konversi_ke_dasar", konversiKeDasar)
                put("harga_jual", hargaJual)
                put("is_default", if (isDefault) 1 else 0)
                put("stok", stok)
            }

            val satuanId = db.insertOrThrow("satuan_produk", null, data)

            if (isDefault) {
                val dataProduk = ContentValues().apply {
                    put("harga_jual", hargaJual)
                    put("stok", stok)
                }

                val produkDiperbarui = db.update(
                    "produk",
                    dataProduk,
                    "id = ?",
                    arrayOf(produkId.toString())
                )

                if (produkDiperbarui <= 0) {
                    throw IllegalStateException("Gagal memperbarui data produk.")
                }
            }

            if (stok > 0) {
                val mutasi = ContentValues().apply {
                    put("produk_id", produkId)
                    put("tanggal", System.currentTimeMillis())
                    put("jenis", "MASUK")
                    put("jumlah", stok)
                    put("keterangan", "Stok awal")
                    put("satuan_id", satuanId)
                    put("nama_produk", namaProduk)
                    put("nama_satuan", namaSatuan.trim())
                }
                db.insertOrThrow("mutasi_stok", null, mutasi)
            }

            db.setTransactionSuccessful()
            return satuanId
        } finally {
            db.endTransaction()
        }
    }

    fun jadikanSatuanDefault(id: Int): Int {
        val db = writableDatabase
        db.beginTransaction()

        try {
            var produkId: Int? = null
            var hargaJual = 0L
            var stok = 0

            db.rawQuery(
                "SELECT produk_id, harga_jual, stok FROM satuan_produk WHERE id = ?",
                arrayOf(id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    produkId = cursor.getInt(0)
                    hargaJual = cursor.getLong(1)
                    stok = cursor.getInt(2)
                }
            }

            val idProduk = produkId ?: return 0

            val defaultLama = ContentValues().apply {
                put("is_default", 0)
            }
            db.update(
                "satuan_produk",
                defaultLama,
                "produk_id = ? AND is_default = 1",
                arrayOf(idProduk.toString())
            )

            val defaultBaru = ContentValues().apply {
                put("is_default", 1)
            }
            val satuanDiperbarui = db.update(
                "satuan_produk",
                defaultBaru,
                "id = ? AND produk_id = ?",
                arrayOf(id.toString(), idProduk.toString())
            )

            if (satuanDiperbarui != 1) {
                throw IllegalStateException("Gagal menetapkan satuan default.")
            }

            val dataProduk = ContentValues().apply {
                put("harga_jual", hargaJual)
                put("stok", stok)
            }
            val produkDiperbarui = db.update(
                "produk",
                dataProduk,
                "id = ?",
                arrayOf(idProduk.toString())
            )

            if (produkDiperbarui != 1) {
                throw IllegalStateException("Gagal menyinkronkan data produk.")
            }

            db.setTransactionSuccessful()
            return 1
        } finally {
            db.endTransaction()
        }
    }

    fun ubahSatuanProduk(
        id: Int,
        namaSatuan: String,
        konversiKeDasar: Int,
        hargaJual: Long
    ): Int {
        require(namaSatuan.isNotBlank()) { "Nama satuan tidak boleh kosong." }
        require(konversiKeDasar > 0) { "Konversi harus lebih dari 0." }
        require(hargaJual >= 0) { "Harga jual tidak boleh negatif." }

        val db = writableDatabase
        db.beginTransaction()

        try {
            var produkId: Int? = null
            var isDefault = false

            db.rawQuery(
                "SELECT produk_id, is_default FROM satuan_produk WHERE id = ?",
                arrayOf(id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    produkId = cursor.getInt(0)
                    isDefault = cursor.getInt(1) == 1
                }
            }

            if (produkId == null) {
                return 0
            }

            val data = ContentValues().apply {
                put("nama_satuan", namaSatuan.trim())
                put("konversi_ke_dasar", konversiKeDasar)
                put("harga_jual", hargaJual)
            }

            val jumlahDiubah = db.update(
                "satuan_produk",
                data,
                "id = ?",
                arrayOf(id.toString())
            )

            if (jumlahDiubah > 0 && isDefault) {
                val hargaProduk = ContentValues().apply {
                    put("harga_jual", hargaJual)
                }

                val produkDiperbarui = db.update(
                    "produk",
                    hargaProduk,
                    "id = ?",
                    arrayOf(produkId.toString())
                )

                if (produkDiperbarui <= 0) {
                    throw IllegalStateException(
                        "Gagal menyinkronkan harga satuan default ke produk."
                    )
                }
            }

            db.setTransactionSuccessful()
            return jumlahDiubah
        } finally {
            db.endTransaction()
        }
    }

    fun ubahStokSatuanProduk(id: Int, stok: Int): Int {
        require(stok >= 0) { "Stok tidak boleh negatif." }

        val data = ContentValues().apply {
            put("stok", stok)
        }

        val db = writableDatabase
        db.beginTransaction()
        try {
            var stokLama = 0
            var produkId: Int? = null
            var namaSatuan = "UNIT"
            var isDefault = false

            db.rawQuery(
                "SELECT produk_id, nama_satuan, stok, is_default FROM satuan_produk WHERE id = ?",
                arrayOf(id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    produkId = cursor.getInt(0)
                    namaSatuan = cursor.getString(1) ?: "UNIT"
                    stokLama = cursor.getInt(2)
                    isDefault = cursor.getInt(3) == 1
                }
            }

            val namaProduk = produkId?.let { idProduk ->
                db.rawQuery(
                    "SELECT nama FROM produk WHERE id = ?",
                    arrayOf(idProduk.toString())
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }

            val jumlahDiubah = db.update(
                "satuan_produk",
                data,
                "id = ?",
                arrayOf(id.toString())
            )

            if (jumlahDiubah > 0) {
                if (isDefault && produkId != null) {
                    val dataProduk = ContentValues().apply {
                        put("stok", stok)
                    }

                    val produkDiperbarui = db.update(
                        "produk",
                        dataProduk,
                        "id = ?",
                        arrayOf(produkId.toString())
                    )

                    if (produkDiperbarui != 1) {
                        throw IllegalStateException(
                            "Gagal menyinkronkan stok satuan default ke produk."
                        )
                    }
                }

                val selisih = stok - stokLama
                if (selisih != 0 && produkId != null) {
                    val mutasi = ContentValues().apply {
                        put("produk_id", produkId)
                        put("tanggal", System.currentTimeMillis())
                        put("jenis", if (selisih > 0) "MASUK" else "KELUAR")
                        put("jumlah", kotlin.math.abs(selisih))
                        put("keterangan", "Penyesuaian stok satuan $namaSatuan")
                        put("satuan_id", id)
                        namaProduk?.let { put("nama_produk", it) }
                        put("nama_satuan", namaSatuan)
                    }
                    db.insertOrThrow("mutasi_stok", null, mutasi)
                }
            }

            db.setTransactionSuccessful()
            return jumlahDiubah
        } finally {
            db.endTransaction()
        }
    }

    fun hapusSatuanProduk(id: Int): Int {
        val db = writableDatabase
        db.beginTransaction()

        try {
            var ditemukan = false
            var isDefault = false

            db.rawQuery(
                "SELECT is_default FROM satuan_produk WHERE id = ?",
                arrayOf(id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    ditemukan = true
                    isDefault = cursor.getInt(0) == 1
                }
            }

            if (!ditemukan || isDefault) return 0

            val pernahDipakai = db.rawQuery(
                """
                SELECT EXISTS(
                    SELECT 1 FROM detail_transaksi WHERE satuan_id = ?
                ) OR EXISTS(
                    SELECT 1 FROM mutasi_stok WHERE satuan_id = ?
                )
                """.trimIndent(),
                arrayOf(id.toString(), id.toString())
            ).use { cursor ->
                cursor.moveToFirst() && cursor.getInt(0) == 1
            }

            if (pernahDipakai) return 0

            val hasil = db.delete(
                "satuan_produk", "id = ?", arrayOf(id.toString())
            )

            db.setTransactionSuccessful()
            return hasil
        } finally {
            db.endTransaction()
        }
    }

    fun hapusProduk(id: Int): Int {
        val db = writableDatabase
        db.beginTransaction()

        try {
            val ditemukan = db.rawQuery(
                "SELECT 1 FROM produk WHERE id = ?",
                arrayOf(id.toString())
            ).use { cursor -> cursor.moveToFirst() }

            if (!ditemukan) return 0

            val memilikiRiwayat = db.rawQuery(
                """
                SELECT EXISTS(
                    SELECT 1 FROM detail_transaksi WHERE produk_id = ?
                ) OR EXISTS(
                    SELECT 1 FROM mutasi_stok WHERE produk_id = ?
                )
                """.trimIndent(),
                arrayOf(id.toString(), id.toString())
            ).use { cursor ->
                cursor.moveToFirst() && cursor.getInt(0) == 1
            }

            if (memilikiRiwayat) return 0

            val hasil = db.delete(
                "produk", "id = ?", arrayOf(id.toString())
            )

            db.setTransactionSuccessful()
            return hasil
        } finally {
            db.endTransaction()
        }
    }

    fun tambahStokSatuanProduk(id: Int, jumlah: Int): Int {
        require(jumlah > 0) { "Jumlah stok tambahan harus lebih dari 0." }

        val db = writableDatabase
        db.beginTransaction()
        try {
            var produkId = 0
            var namaProduk = ""
            var namaSatuan = "UNIT"
            var stokLama = 0
            var isDefault = false

            db.rawQuery(
                """
                SELECT s.produk_id, p.nama, s.nama_satuan, s.stok, s.is_default
                FROM satuan_produk s
                INNER JOIN produk p ON p.id = s.produk_id
                WHERE s.id = ?
                """.trimIndent(),
                arrayOf(id.toString())
            ).use { cursor ->
                if (!cursor.moveToFirst()) return 0
                produkId = cursor.getInt(0)
                namaProduk = cursor.getString(1) ?: ""
                namaSatuan = cursor.getString(2) ?: "UNIT"
                stokLama = cursor.getInt(3)
                isDefault = cursor.getInt(4) == 1
            }

            val stokBaru = Math.addExact(stokLama, jumlah)
            val dataSatuan = ContentValues().apply {
                put("stok", stokBaru)
            }

            if (db.update(
                    "satuan_produk", dataSatuan, "id = ?",
                    arrayOf(id.toString())
                ) != 1
            ) {
                throw IllegalStateException("Gagal memperbarui stok satuan.")
            }

            if (isDefault) {
                val dataProduk = ContentValues().apply {
                    put("stok", stokBaru)
                }
                if (db.update(
                        "produk", dataProduk, "id = ?",
                        arrayOf(produkId.toString())
                    ) != 1
                ) {
                    throw IllegalStateException("Gagal menyinkronkan stok produk.")
                }
            }

            val mutasi = ContentValues().apply {
                put("produk_id", produkId)
                put("tanggal", System.currentTimeMillis())
                put("jenis", "MASUK")
                put("jumlah", jumlah)
                put("keterangan", "Penambahan stok melalui scan barcode")
                put("satuan_id", id)
                put("nama_produk", namaProduk)
                put("nama_satuan", namaSatuan)
            }
            db.insertOrThrow("mutasi_stok", null, mutasi)

            db.setTransactionSuccessful()
            return 1
        } finally {
            db.endTransaction()
        }
    }

    fun prosesReturTransaksi(
        transaksiId: Int,
        detailId: Int,
        jumlah: Int,
        kondisiBarang: String,
        alasan: String = "",
        refundDibayar: Boolean = true
    ): Long {
        require(jumlah > 0) { "Jumlah retur harus lebih dari 0." }

        val kondisi = kondisiBarang.trim().uppercase()
        require(
            kondisi == "LAYAK_JUAL" || kondisi == "RUSAK"
        ) { "Kondisi barang tidak valid." }

        val db = writableDatabase
        db.beginTransaction()

        try {
            var produkId: Int? = null
            var namaProduk = ""
            var hargaModal = 0L
            var hargaJual = 0L
            var jumlahTerjual = 0
            var jumlahReturLama = 0
            var satuanId: Int? = null
            var namaSatuan = "UNIT"
            var keuntunganLama = 0L
            var ditemukan = false

            db.rawQuery(
                """
                SELECT d.produk_id, d.nama_produk, d.harga_modal, d.harga_jual,
                       d.jumlah, d.jumlah_retur, d.satuan_id, d.nama_satuan,
                       d.keuntungan
                FROM detail_transaksi d
                INNER JOIN transaksi t ON t.id = d.transaksi_id
                WHERE d.id = ? AND d.transaksi_id = ?
                """.trimIndent(),
                arrayOf(detailId.toString(), transaksiId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    ditemukan = true
                    produkId = if (cursor.isNull(0)) null else cursor.getInt(0)
                    namaProduk = cursor.getString(1) ?: ""
                    hargaModal = cursor.getLong(2)
                    hargaJual = cursor.getLong(3)
                    jumlahTerjual = cursor.getInt(4)
                    jumlahReturLama = cursor.getInt(5)
                    satuanId = if (cursor.isNull(6)) null else cursor.getInt(6)
                    namaSatuan = cursor.getString(7) ?: "UNIT"
                    keuntunganLama = cursor.getLong(8)
                }
            }

            if (!ditemukan) {
                throw IllegalStateException("Detail transaksi tidak ditemukan.")
            }

            val sisa = jumlahTerjual - jumlahReturLama
            if (jumlah > sisa) {
                throw IllegalArgumentException(
                    "Jumlah retur melebihi sisa. Maksimal: $sisa."
                )
            }

            var totalKotorTransaksi = java.math.BigInteger.ZERO
            var totalKotorSudahDiretur = java.math.BigInteger.ZERO
            var jumlahSemuaTerjual = 0L
            var jumlahSemuaDiretur = 0L

            db.rawQuery(
                """
                SELECT subtotal, harga_jual, jumlah, jumlah_retur
                FROM detail_transaksi
                WHERE transaksi_id = ?
                """.trimIndent(),
                arrayOf(transaksiId.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    totalKotorTransaksi = totalKotorTransaksi.add(
                        java.math.BigInteger.valueOf(cursor.getLong(0))
                    )
                    totalKotorSudahDiretur = totalKotorSudahDiretur.add(
                        java.math.BigInteger.valueOf(cursor.getLong(1))
                            .multiply(java.math.BigInteger.valueOf(cursor.getLong(3).toLong()))
                    )
                    jumlahSemuaTerjual = Math.addExact(
                        jumlahSemuaTerjual, cursor.getLong(2)
                    )
                    jumlahSemuaDiretur = Math.addExact(
                        jumlahSemuaDiretur, cursor.getLong(3)
                    )
                }
            }

            if (totalKotorTransaksi.signum() <= 0) {
                throw IllegalStateException("Total kotor transaksi tidak valid.")
            }

            val transaksiData = db.rawQuery(
                "SELECT total, diskon FROM transaksi WHERE id = ?",
                arrayOf(transaksiId.toString())
            ).use { cursor ->
                if (!cursor.moveToFirst()) {
                    throw IllegalStateException("Transaksi tidak ditemukan.")
                }
                Pair(cursor.getLong(0), cursor.getLong(1))
            }

            val totalTransaksiLama = transaksiData.first
            val diskonTersisa = transaksiData.second

            val alokasiDiskonSebelumnya = db.rawQuery(
                """
                SELECT COALESCE(SUM(diskon_dialokasikan), 0)
                FROM retur_transaksi
                WHERE transaksi_id = ?
                """.trimIndent(),
                arrayOf(transaksiId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            }

            val diskonAwal = Math.addExact(
                diskonTersisa, alokasiDiskonSebelumnya
            )
            if (diskonAwal < 0L ||
                java.math.BigInteger.valueOf(diskonAwal) > totalKotorTransaksi
            ) {
                throw IllegalStateException("Data diskon transaksi tidak valid.")
            }

            val nilaiReturKotor = Math.multiplyExact(
                hargaJual, jumlah.toLong()
            )
            val returnedGrossAfter = totalKotorSudahDiretur.add(
                java.math.BigInteger.valueOf(nilaiReturKotor)
            )
            val jumlahDireturSetelah = Math.addExact(
                jumlahSemuaDiretur, jumlah.toLong()
            )
            val jumlahTerjualValid = jumlahSemuaTerjual

            val alokasiDiskonKumulatif = if (
                jumlahDireturSetelah == jumlahTerjualValid
            ) {
                java.math.BigInteger.valueOf(diskonAwal)
            } else {
                java.math.BigInteger.valueOf(diskonAwal)
                    .multiply(returnedGrossAfter)
                    .divide(totalKotorTransaksi)
            }.longValueExact()

            val alokasiDiskonKaliIni = Math.subtractExact(
                alokasiDiskonKumulatif, alokasiDiskonSebelumnya
            )
            if (alokasiDiskonKaliIni < 0L ||
                alokasiDiskonKaliIni > nilaiReturKotor
            ) {
                throw IllegalStateException("Alokasi diskon retur tidak valid.")
            }

            val totalRefund = nilaiReturKotor - alokasiDiskonKaliIni
            val totalBaru = totalTransaksiLama - totalRefund
            val diskonBaru = diskonTersisa - alokasiDiskonKaliIni

            if (totalBaru < 0L || diskonBaru < 0L) {
                throw IllegalStateException(
                    "Total atau diskon transaksi tidak valid setelah retur."
                )
            }

            val keuntunganDikurangi = if (kondisi == "LAYAK_JUAL") {
                Math.multiplyExact(
                    hargaJual - hargaModal, jumlah.toLong()
                )
            } else {
                nilaiReturKotor
            }

            val detailDiperbarui = ContentValues().apply {
                put("jumlah_retur", jumlahReturLama + jumlah)
                put(
                    "keuntungan",
                    Math.subtractExact(keuntunganLama, keuntunganDikurangi)
                )
            }

            if (db.update(
                    "detail_transaksi",
                    detailDiperbarui,
                    "id = ? AND transaksi_id = ?",
                    arrayOf(detailId.toString(), transaksiId.toString())
                ) != 1
            ) {
                throw IllegalStateException("Gagal memperbarui detail retur.")
            }

            val dataTransaksi = ContentValues().apply {
                put("total", totalBaru)
                put("diskon", diskonBaru)
            }

            if (db.update(
                    "transaksi",
                    dataTransaksi,
                    "id = ?",
                    arrayOf(transaksiId.toString())
                ) != 1
            ) {
                throw IllegalStateException("Gagal memperbarui transaksi.")
            }

            if (kondisi == "LAYAK_JUAL") {
                if (produkId == null || satuanId == null) {
                    throw IllegalStateException(
                        "Produk atau satuan pada transaksi tidak ditemukan."
                    )
                }

                var stokLama = 0
                var isDefault = false

                db.rawQuery(
                    """
                    SELECT stok, is_default
                    FROM satuan_produk
                    WHERE id = ? AND produk_id = ?
                    """.trimIndent(),
                    arrayOf(satuanId.toString(), produkId.toString())
                ).use { cursor ->
                    if (!cursor.moveToFirst()) {
                        throw IllegalStateException(
                            "Satuan produk untuk pengembalian stok tidak ditemukan."
                        )
                    }
                    stokLama = cursor.getInt(0)
                    isDefault = cursor.getInt(1) == 1
                }

                val stokBaru = Math.addExact(stokLama, jumlah)
                val dataSatuan = ContentValues().apply {
                    put("stok", stokBaru)
                }

                if (db.update(
                        "satuan_produk",
                        dataSatuan,
                        "id = ? AND produk_id = ?",
                        arrayOf(satuanId.toString(), produkId.toString())
                    ) != 1
                ) {
                    throw IllegalStateException("Gagal mengembalikan stok satuan.")
                }

                if (isDefault) {
                    val dataProduk = ContentValues().apply {
                        put("stok", stokBaru)
                    }
                    if (db.update(
                            "produk",
                            dataProduk,
                            "id = ?",
                            arrayOf(produkId.toString())
                        ) != 1
                    ) {
                        throw IllegalStateException(
                            "Gagal menyinkronkan stok produk."
                        )
                    }
                }

                val mutasi = ContentValues().apply {
                    put("produk_id", produkId)
                    put("tanggal", System.currentTimeMillis())
                    put("jenis", "MASUK")
                    put("jumlah", jumlah)
                    put("keterangan", "Retur barang layak jual")
                    put("transaksi_id", transaksiId)
                    put("satuan_id", satuanId)
                    put("nama_produk", namaProduk)
                    put("nama_satuan", namaSatuan)
                }
                db.insertOrThrow("mutasi_stok", null, mutasi)
            }

            val dataRetur = ContentValues().apply {
                put("transaksi_id", transaksiId)
                put("detail_id", detailId)
                put("tanggal", System.currentTimeMillis())
                put("jumlah", jumlah)
                put("alasan", alasan.trim())
                put("total_refund", totalRefund)
                put("kondisi_barang", kondisi)
                put("refund_dibayar", if (refundDibayar) 1 else 0)
                put("diskon_dialokasikan", alokasiDiskonKaliIni)
            }

            db.insertOrThrow("retur_transaksi", null, dataRetur)

            db.setTransactionSuccessful()
            return totalRefund
        } finally {
            db.endTransaction()
        }
    }

    fun ambilSemuaMutasiStok(): List<MutasiStokDatabase> {
        val hasil = mutableListOf<MutasiStokDatabase>()

        readableDatabase.rawQuery(
            """
            SELECT
                id,
                produk_id,
                tanggal,
                jenis,
                jumlah,
                keterangan,
                transaksi_id,
                satuan_id,
                COALESCE(NULLIF(nama_produk, ''), 'Produk tidak tersedia') AS nama_produk,
                COALESCE(NULLIF(nama_satuan, ''), 'UNIT') AS nama_satuan
            FROM mutasi_stok
            ORDER BY tanggal DESC, id DESC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                hasil.add(
                    MutasiStokDatabase(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                        produkId = cursor.getInt(cursor.getColumnIndexOrThrow("produk_id"))
                            .let { if (cursor.isNull(cursor.getColumnIndexOrThrow("produk_id"))) null else it },
                        tanggal = cursor.getLong(cursor.getColumnIndexOrThrow("tanggal")),
                        jenis = cursor.getString(cursor.getColumnIndexOrThrow("jenis")),
                        jumlah = cursor.getInt(cursor.getColumnIndexOrThrow("jumlah")),
                        keterangan = cursor.getString(cursor.getColumnIndexOrThrow("keterangan")),
                        transaksiId = cursor.getLong(cursor.getColumnIndexOrThrow("transaksi_id"))
                            .let { if (cursor.isNull(cursor.getColumnIndexOrThrow("transaksi_id"))) null else it },
                        satuanId = cursor.getInt(cursor.getColumnIndexOrThrow("satuan_id"))
                            .let { if (cursor.isNull(cursor.getColumnIndexOrThrow("satuan_id"))) null else it },
                        namaProduk = cursor.getString(cursor.getColumnIndexOrThrow("nama_produk")),
                        namaSatuan = cursor.getString(cursor.getColumnIndexOrThrow("nama_satuan"))
                    )
                )
            }
        }

        return hasil
    }

}


data class MutasiStokDatabase(
    val id: Int,
    val produkId: Int?,
    val tanggal: Long,
    val jenis: String,
    val jumlah: Int,
    val keterangan: String?,
    val transaksiId: Long?,
    val satuanId: Int?,
    val namaProduk: String,
    val namaSatuan: String
)

data class SatuanProdukDatabase(
    val id: Int,
    val produkId: Int,
    val namaSatuan: String,
    val konversiKeDasar: Int,
    val hargaJual: Long,
    val isDefault: Boolean,
    val stok: Int
)

data class ProdukDatabase(
    val id: Int,
    val kode: String,
    val nama: String,
    val kategori: String,
    val hargaModal: Long,
    val hargaJual: Long,
    val stok: Int
)

data class ItemKeranjang(
    val produkId: Int,
    val jumlah: Int,
    val satuanId: Int? = null
)

data class HasilCheckout(
    val berhasil: Boolean,
    val transaksiId: Long = -1,
    val total: Long = 0,
    val kembalian: Long = 0,
    val pesan: String = ""
)

data class HariOperasionalDatabase(
    val id: Long,
    val tanggalMulai: Long,
    val tanggalSelesai: Long,
    val status: String
)

data class TransaksiDatabase(
    val id: Int,
    val nomor: String,
    val tanggal: Long,
    val total: Long,
    val diskon: Long = 0,
    val bayar: Long,
    val kembalian: Long,
    val status: String,
    val hariOperasionalId: Long? = null
)

data class ReturTransaksiDatabase(
    val detailId: Int,
    val jumlah: Int,
    val kondisiBarang: String,
    val totalRefund: Long,
    val diskonDialokasikan: Long
)

data class DetailTransaksiDatabase(
    val id: Int,
    val produkId: Int? = null,
    val namaProduk: String,
    val hargaModal: Long,
    val hargaJual: Long,
    val jumlah: Int,
    val subtotal: Long,
    val keuntungan: Long,
    val jumlahRetur: Int,
    val namaSatuan: String = "UNIT",
    val faktorKonversi: Int = 1,
    val jumlahDasar: Int = 0,
    val satuanId: Int? = null
)
