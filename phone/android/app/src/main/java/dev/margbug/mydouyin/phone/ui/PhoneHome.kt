package dev.margbug.mydouyin.phone.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject

private data class FeedItem(
    val title: String,
    val subtitle: String,
)

@Composable
fun PhoneHome() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("phone-core", Context.MODE_PRIVATE)
    }

    var items by remember { mutableStateOf<List<FeedItem>>(emptyList()) }
    var status by remember { mutableStateOf("正在连接本地 Go 核心…") }

    LaunchedEffect(Unit) {
        repeat(30) {
            val base = prefs.getString("apiBaseUrl", null)
            val token = prefs.getString("token", null)

            if (base != null && token != null) {
                val loaded = runCatching {
                    withContext(Dispatchers.IO) {
                        val http = OkHttpClient()

                        val channelsRequest = okhttp3.Request.Builder()
                            .url("$base/api/v1/modes/douyin/channels")
                            .header("Authorization", "Bearer $token")
                            .build()

                        val channel = http.newCall(channelsRequest).execute().use { response ->
                            check(response.isSuccessful) { "API ${response.code}" }

                            val root = JSONObject(response.body?.string().orEmpty())
                            val channels = root.optJSONArray("channels")
                            channels?.optJSONObject(0)?.optString("id").orEmpty()
                        }

                        val feedRequest = okhttp3.Request.Builder()
                            .url("$base/api/v1/modes/douyin/feed?channel=$channel")
                            .header("Authorization", "Bearer $token")
                            .build()

                        http.newCall(feedRequest).execute().use { response ->
                            check(response.isSuccessful) { "Feed API ${response.code}" }

                            val feed = JSONObject(response.body?.string().orEmpty())
                            val cards = feed.optJSONArray("items")

                            buildList {
                                if (cards != null) {
                                    for (i in 0 until cards.length()) {
                                        val card = cards.optJSONObject(i) ?: continue
                                        add(
                                            FeedItem(
                                                title = card.optString("title", "抖音视频"),
                                                subtitle = card.optString("author"),
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                loaded
                    .onSuccess {
                        items = it
                        status = if (it.isEmpty()) {
                            "暂时没有内容，稍后再试"
                        } else {
                            "为你推荐"
                        }
                    }
                    .onFailure {
                        status = "加载失败：${it.message ?: "未知错误"}"
                    }

                return@LaunchedEffect
            }

            delay(300)
        }

        status = "Go 核心启动超时，请重启应用"
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF101114),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "MyDouyin",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "抖音 · 手机版",
                            color = Color(0xFFB4B5BC),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Text(
                        text = "搜索",
                        color = Color.White,
                        modifier = Modifier
                            .background(
                                color = Color(0xFF25262C),
                                shape = RoundedCornerShape(18.dp),
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                when {
                    status.startsWith("正在") -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = Color(0xFFFE2C55),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = status,
                                    color = Color.LightGray,
                                )
                            }
                        }
                    }

                    items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = status,
                                color = Color.LightGray,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(
                                horizontal = 16.dp,
                                vertical = 8.dp,
                            ),
                        ) {
                            item {
                                Text(
                                    text = status,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }

                            items(items) { card ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .background(
                                            color = Color(0xFF1C1D22),
                                            shape = RoundedCornerShape(16.dp),
                                        )
                                        .padding(16.dp),
                                ) {
                                    Text(
                                        text = card.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (card.subtitle.isNotBlank()) {
                                        Text(
                                            text = card.subtitle,
                                            color = Color(0xFFB4B5BC),
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
