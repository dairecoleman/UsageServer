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
import java.util.Calendar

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
                    Column(modifier = Modifier.fillMaxSize()) {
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
                                .weight(5f),
                            usageList = usageList
                        )
                        Button(
                            onClick = { realUsageList = statsServer.getRealUsageData(context) },
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("Refresh Real Stats")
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
fun UsageStatsUI(modifier: Modifier = Modifier, usageList: List<Pair<String, Int>>) {

    Column(modifier = modifier) {
        usageList.forEach { (pkg, mins) ->
            Text(text = "$pkg: $mins min")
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

    fun getFakeUsageData(): List<Pair<String, Int>> {
        return listOf(
            "com.whatsapp" to (0..100).random(),
            "com.spotify.music" to (0..100).random(),
            "com.android.chrome" to (0..100).random()
        )
    }

    fun getRealUsageData(context: Context): List<Pair<String, Int>> {
        /*val usageList = listOf(
            "com.whatsapp" to 5,
            "com.spotify.music" to 5,
            "com.android.chrome" to 5
        )*/
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
        val stats = usm.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            cal.timeInMillis,
            System.currentTimeMillis()
        )
        return stats
            //.filter { it.totalTimeInForeground > 0 }
            .map { it.packageName to (it.totalTimeInForeground / 60000).toInt() }
            .sortedByDescending { it.second } // optional: sort by usage
    }
}