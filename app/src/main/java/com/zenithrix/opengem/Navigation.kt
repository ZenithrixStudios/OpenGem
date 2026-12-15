package com.zenithrix.opengem

import androidx.compose.runtime.Composable
import com.zenithrix.opengem.ui.chat.ChatScreen
import com.zenithrix.opengem.ui.chat.ChatViewModel

@Composable
fun MainNavigation(viewModel: ChatViewModel? = null) {
    if (viewModel != null) {
        ChatScreen(viewModel = viewModel)
    } else {
        ChatScreen()
    }
}
