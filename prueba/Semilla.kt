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
        val hc = getSystemService(HealthConnectManager::class.java); val now = Instant.now(); val a = now.minusSeconds(15000)
        // 3.000 registros de una sola lectura, uno cada 5 segundos
        val all = (0L until 3000L).map { val t = a.plusSeconds(it * 5); HeartRateRecord.Builder(Metadata.Builder().build(), t, t.plusMillis(900), listOf(HeartRateRecord.HeartRateSample(90 + it / 60, t))).build() }
        fun put(k: Int) { if (k >= all.size) { Log.i("SEMILLA", "guardadas ${all.size}"); finish(); return }
            hc.insertRecords(all.subList(k, minOf(k + 500, all.size)), mainExecutor, object : OutcomeReceiver<InsertRecordsResponse, HealthConnectException> {
                override fun onResult(x: InsertRecordsResponse) = put(k + 500)
                override fun onError(e: HealthConnectException) { Log.e("SEMILLA", "error $e"); finish() }
            }) }
        put(0)
    }
}
