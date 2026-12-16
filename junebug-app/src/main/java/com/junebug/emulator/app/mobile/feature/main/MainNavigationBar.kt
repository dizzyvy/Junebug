package com.junebug.emulator.app.mobile.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

@Composable
fun MainNavigationBar(
    currentRoute: MainRoute?,
    navController: NavHostController,
) {
    AnimatedVisibility(
        visible = currentRoute?.showBottomNavigation != false,
        enter = expandVertically(),
        exit = shrinkVertically(),
    ) {
        JunebugNavigationBar(currentRoute, navController)
    }
}

@Composable
private fun JunebugNavigationBar(
    currentRoute: MainRoute?,
    navController: NavHostController,
) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF141E30)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(69.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainNavigationRoutes.values().forEach { destination ->
                val isSelected = currentRoute?.root == destination.route
                val iconDrawable = if (isSelected) destination.selectedIcon else destination.unselectedIcon

                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                navController.navigate(destination.route.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = false
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(54.dp)
                                .height(30.dp)
                                .background(
                                    if (isSelected) Color(0xFFDEF67C) else Color.Transparent,
                                    RoundedCornerShape(12.dp),
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = iconDrawable,
                            contentDescription = stringResource(destination.titleId),
                            tint = if (isSelected) Color(0xFF182235) else Color(0xFFAFB9CA),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(destination.titleId),
                        color = if (isSelected) Color(0xFFDEF67C) else Color(0xFFAFB9CA),
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    )
                }
            }
        }
        Spacer(
            modifier =
                Modifier.windowInsetsBottomHeight(
                    androidx.compose.foundation.layout.WindowInsets.navigationBars,
                ),
        )
    }
}
