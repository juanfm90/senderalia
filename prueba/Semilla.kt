package io.github.juanfm90.senderalia
import android.app.Activity
import android.health.connect.*
import android.health.connect.datatypes.*
import android.os.Bundle
import android.os.OutcomeReceiver
import android.util.Log
import java.time.Instant
class Semilla : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val hc = getSystemService(HealthConnectManager::class.java); val now = Instant.now(); val a = now.minusSeconds(900)
        val s = (0L until 899L step 5).map { HeartRateRecord.HeartRateSample(110 + it / 30, a.plusSeconds(it)) }
        val r = HeartRateRecord.Builder(Metadata.Builder().build(), a, now, s).build()
        hc.insertRecords(listOf(r), mainExecutor, object : OutcomeReceiver<InsertRecordsResponse, HealthConnectException> {
            override fun onResult(x: InsertRecordsResponse) { Log.i("SEMILLA", "guardadas ${s.size}"); finish() }
            override fun onError(e: HealthConnectException) { Log.e("SEMILLA", "error $e"); finish() }
        })
    }
}
