package com.alfian.kasir

import java.math.BigInteger
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class KasirCalculationsTest {

    @Test
    fun checkoutExactPaymentHasNoChange() {
        assertEquals(0L, KasirCalculations.kembalian(50_000L, 50_000L))
    }

    @Test
    fun checkoutOverpaymentReturnsChange() {
        assertEquals(20_000L, KasirCalculations.kembalian(100_000L, 80_000L))
    }

    @Test
    fun checkoutNotInputPaymentKeepsLegacyZeroChange() {
        assertEquals(0L, KasirCalculations.kembalian(0L, 80_000L))
    }

    @Test
    fun checkoutUnderpaymentIsRejected() {
        assertThrowsIllegalArgument {
            KasirCalculations.kembalian(79_999L, 80_000L)
        }
    }

    @Test
    fun discountCalculationSubtractsNominalDiscount() {
        assertEquals(75_000L, KasirCalculations.totalSetelahDiskon(100_000L, 25_000L))
    }

    @Test
    fun discountAboveSubtotalIsRejected() {
        assertThrowsIllegalArgument {
            KasirCalculations.totalSetelahDiskon(100_000L, 100_001L)
        }
    }

    @Test
    fun returDiscountAllocationUsesReturnedGrossRatio() {
        val alokasi = KasirCalculations.alokasiDiskonReturKumulatif(
            diskonAwal = 10_000L,
            returnedGrossAfter = BigInteger.valueOf(25_000L),
            totalKotorTransaksi = BigInteger.valueOf(100_000L),
            jumlahDireturSetelah = 1L,
            jumlahTerjualValid = 4L
        )

        assertEquals(2_500L, alokasi)
    }

    @Test
    fun returDiscountAllocationFullReturnAllocatesAllDiscount() {
        val alokasi = KasirCalculations.alokasiDiskonReturKumulatif(
            diskonAwal = 10_000L,
            returnedGrossAfter = BigInteger.valueOf(100_000L),
            totalKotorTransaksi = BigInteger.valueOf(100_000L),
            jumlahDireturSetelah = 4L,
            jumlahTerjualValid = 4L
        )

        assertEquals(10_000L, alokasi)
    }

    @Test
    fun operationalDayBeforeResetBelongsToPreviousDay() {
        val sebelumReset = waktu(2026, 12, 6, 3, 30)
        val awal = KasirCalculations.awalHariOperasional(sebelumReset, 4, 0)

        assertEquals(waktu(2026, 12, 5, 4, 0), awal)
    }

    @Test
    fun operationalDayAtResetStartsNewDay() {
        val tepatReset = waktu(2026, 12, 6, 4, 0)
        val awal = KasirCalculations.awalHariOperasional(tepatReset, 4, 0)

        assertEquals(tepatReset, awal)
    }

    @Test
    fun operationalDayEndIsOneMillisecondBeforeNextReset() {
        val siang = waktu(2026, 12, 6, 12, 0)
        val akhir = KasirCalculations.akhirHariOperasional(siang, 4, 0)

        assertEquals(waktu(2026, 12, 7, 4, 0) - 1L, akhir)
    }

    @Test
    fun nextResetAfterResetTimeIsTomorrow() {
        val siang = waktu(2026, 12, 6, 12, 0)
        val reset = KasirCalculations.resetBerikutnya(siang, 4, 0)

        assertEquals(waktu(2026, 12, 7, 4, 0), reset)
    }

    private fun waktu(
        tahun: Int,
        bulan: Int,
        tanggal: Int,
        jam: Int,
        menit: Int
    ): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, tahun)
            set(Calendar.MONTH, bulan - 1)
            set(Calendar.DAY_OF_MONTH, tanggal)
            set(Calendar.HOUR_OF_DAY, jam)
            set(Calendar.MINUTE, menit)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.isNotBlank() == true)
        }
    }
}
