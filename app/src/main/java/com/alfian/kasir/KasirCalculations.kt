package com.alfian.kasir

import java.math.BigInteger
import java.util.Calendar

object KasirCalculations {

    fun totalSetelahDiskon(subtotal: Long, diskon: Long): Long {
        require(subtotal >= 0L) { "Subtotal tidak valid" }
        if (diskon < 0L || diskon > subtotal) {
            throw IllegalArgumentException("Diskon tidak valid")
        }
        return subtotal - diskon
    }

    fun kembalian(bayar: Long, total: Long): Long {
        require(total >= 0L) { "Total tidak valid" }
        if (bayar < 0L || (bayar > 0L && bayar < total)) {
            throw IllegalArgumentException("Uang pembayaran kurang")
        }
        return if (bayar == 0L) 0L else bayar - total
    }

    fun alokasiDiskonReturKumulatif(
        diskonAwal: Long,
        returnedGrossAfter: BigInteger,
        totalKotorTransaksi: BigInteger,
        jumlahDireturSetelah: Long,
        jumlahTerjualValid: Long
    ): Long {
        require(diskonAwal >= 0L) { "Diskon awal tidak valid" }
        require(totalKotorTransaksi > BigInteger.ZERO) {
            "Total kotor transaksi tidak valid"
        }

        val nilai = if (jumlahDireturSetelah == jumlahTerjualValid) {
            BigInteger.valueOf(diskonAwal)
        } else {
            BigInteger.valueOf(diskonAwal)
                .multiply(returnedGrossAfter)
                .divide(totalKotorTransaksi)
        }

        if (nilai.bitLength() > 63) {
            throw ArithmeticException("Alokasi diskon melebihi batas Long")
        }
        return nilai.toLong()
    }

    fun awalHariOperasional(waktu: Long, jamReset: Int, menitReset: Int): Long {
        val kalender = Calendar.getInstance()
        kalender.timeInMillis = waktu
        kalender.set(Calendar.HOUR_OF_DAY, jamReset.coerceIn(0, 23))
        kalender.set(Calendar.MINUTE, menitReset.coerceIn(0, 59))
        kalender.set(Calendar.SECOND, 0)
        kalender.set(Calendar.MILLISECOND, 0)

        if (waktu < kalender.timeInMillis) {
            kalender.add(Calendar.DAY_OF_MONTH, -1)
        }
        return kalender.timeInMillis
    }

    fun akhirHariOperasional(waktu: Long, jamReset: Int, menitReset: Int): Long {
        val kalender = Calendar.getInstance()
        kalender.timeInMillis = awalHariOperasional(waktu, jamReset, menitReset)
        kalender.add(Calendar.DAY_OF_MONTH, 1)
        kalender.add(Calendar.MILLISECOND, -1)
        return kalender.timeInMillis
    }

    fun resetBerikutnya(waktu: Long, jamReset: Int, menitReset: Int): Long {
        val kalender = Calendar.getInstance()
        kalender.timeInMillis = waktu
        kalender.set(Calendar.HOUR_OF_DAY, jamReset.coerceIn(0, 23))
        kalender.set(Calendar.MINUTE, menitReset.coerceIn(0, 59))
        kalender.set(Calendar.SECOND, 0)
        kalender.set(Calendar.MILLISECOND, 0)

        if (kalender.timeInMillis <= waktu) {
            kalender.add(Calendar.DAY_OF_MONTH, 1)
        }
        return kalender.timeInMillis
    }
}
