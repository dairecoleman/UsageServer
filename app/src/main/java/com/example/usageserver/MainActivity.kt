package com.example.usageserver

import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.usageserver.ui.theme.UsageServerTheme
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val statsServer = StatsServer(this)
        setContent {
            val context = LocalContext.current
            UsageServerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var usageList by remember { mutableStateOf(statsServer.getFakeUsageData()) }
                    var realUsageList by remember { mutableStateOf(statsServer.getRealUsageData(context)) }
// Column splits the screen vertically
                    Column(modifier = Modifier) {
                        // Top half: Greeting
                        Greeting(
                            modifier = Modifier
                                .weight(1f)
                        )
                        // Refresh button
                        Button(
                            onClick = { usageList = statsServer.getFakeUsageData() },
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("Refresh Fake Stats")
                        }
                        UsageStatsUI(
                            modifier = Modifier
                                .weight(1f),
                            usageList = usageList
                        )
                        Button(
                            onClick = { realUsageList = statsServer.getRealUsageData(context) },
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("Refresh Real Stats")
                        }
                        Button(
                            onClick = { statsServer.appendUsageDataToCsv(realUsageList) },
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("Make csv")
                        }
                        // Show number of items in real list
                        Text("Real usage items: ${realUsageList.size}", modifier = Modifier.padding(8.dp))
                        UsageStatsUI(
                            modifier = Modifier
                                .weight(5f),
                            usageList = realUsageList
                        )
                    }
            }
        }
    }
}

@Composable
fun UsageStatsUI(modifier: Modifier = Modifier, usageList: List<Triple<String, String, Int>>) {

    Column(modifier = modifier) {
        usageList.forEach { (date, pkg, mins) ->
            Text(text = "$date $pkg: $mins min")
        }
    }
}

@Composable
fun Greeting(modifier: Modifier = Modifier) {
    Text(
        text = "Digital Wellbeing Stats (minutes per app):",
        modifier = modifier
    )
}

}

class StatsServer(private val context: Context) {

    fun getFakeUsageData(): List<Triple<String, String, Int>> {
        val today = "2025-10-09"
        return listOf(
            Triple(today,"com.spotify.music", (0..100).random()),
            Triple(today,"com.whatsapp", (0..100).random()),
            Triple(today,"com.android.chrome", (0..100).random())
        )
    }

    fun getRealUsageData(context: Context): List<Triple<String, String, Int>> {

        // Get midnight yesterday
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, -1)
        }.timeInMillis

        // Get midnight today
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val stats = usm.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            start,
            end
        )
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(start))

        return stats
            .filter { it.totalTimeInForeground > 60000 }
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                val totalMins = (list.maxOf { it.totalTimeInForeground } / 60000).toInt()
                Triple(dateStr, pkg, totalMins)
            }
            .sortedByDescending { it.third } // optional: sort by usage
    }

    fun appendUsageDataToCsv(data: List<Triple<String, String, Int>> ) {

        // Prepare CSV file in /sdcard/UsageStats/
        val dir = File(context.getExternalFilesDir("UsageStats"), "")
        if (!dir.exists()) dir.mkdirs()
        val csvFile = File(dir, "usage_history.csv")
        val append = csvFile.exists()
        val writer = FileWriter(csvFile, true)

        // Write header if file is new
        if (!append) writer.append("date,package,minutes_foreground\n")

        // Append each line
        data.forEach { (date, pkg, mins) ->
            writer.append("$date,$pkg,$mins\n")
        }

        writer.flush()
        writer.close()
    }
}