package com.example.template.home.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.template.core.ui.theme.RTDarkPressTheme
import com.example.template.home.generated.resources.Res
import com.example.template.home.generated.resources.ic_android
import org.jetbrains.compose.resources.painterResource

@Composable
@Preview
fun HomeScreen(onOpenPlayer: () -> Unit = {}) {
    //val getFeedUseCase = koinInject<GetFeedUseCase>()
    RTDarkPressTheme {
        var showContent by remember { mutableStateOf(false) }
        /* val use = rememberRTViewModel {
           HomeViewModel(getFeedUseCase)
       }
       val list by use.state.collectAsState()*/

        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            Text("标题")
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        //        use.refresh()
                    }
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "点击没有水波纹",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { showContent = !showContent },
                Modifier.fillMaxWidth(),
                shape = ButtonDefaults.textShape
            ) {
                Text("Click me!")
            }
            Spacer(modifier = Modifier.height(8.dp))
            // 播放器模块入口：仅通过导航进入，不与首页业务耦合
            Button(
                onClick = onOpenPlayer,
                Modifier.fillMaxWidth(),
                shape = ButtonDefaults.textShape
            ) {
                Text("打开视频播放器")
            }
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedVisibility(showContent) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(painter = painterResource(Res.drawable.ic_android), null)

                    Text("Compose Multiplatform")
                }
            }
        }
    }

}
