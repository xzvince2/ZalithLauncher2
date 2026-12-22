/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionType
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

private val SidebarWidth = 168.dp
private val CellMinWidth = 92.dp

private enum class InstanceGroup(val titleRes: Int) {
    PINNED(R.string.launcher_group_pinned),
    VANILLA(R.string.versions_manage_category_vanilla),
    MODDED(R.string.versions_manage_category_modloader),
    OTHER(R.string.launcher_group_other)
}

private fun Version.group(): InstanceGroup = when {
    pinnedState -> InstanceGroup.PINNED
    versionType == VersionType.VANILLA -> InstanceGroup.VANILLA
    versionType == VersionType.MODLOADERS -> InstanceGroup.MODDED
    else -> InstanceGroup.OTHER
}

@Composable
fun InstanceGridScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
) {
    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) {
        val versions by VersionsManager.versions.collectAsStateWithLifecycle()
        val current by VersionsManager.currentVersion.collectAsStateWithLifecycle()
        val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()

        val grouped = remember(versions, versions.map { it.pinnedState }) {
            versions.groupBy { it.group() }
                .toSortedMap()
                .mapValues { (_, list) -> list.sortedBy { it.getVersionName().lowercase() } }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f)) {
                InstanceGrid(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    grouped = grouped,
                    selected = current,
                    onSelect = { VersionsManager.saveVersion(it) },
                    onLaunch = { version ->
                        VersionsManager.saveVersion(version)
                        onLaunchGame(version)
                    }
                )

                VerticalDivider()

                InstanceSidebar(
                    modifier = Modifier
                        .width(SidebarWidth)
                        .fillMaxHeight(),
                    version = current,
                    onLaunch = { onLaunchGame(current) },
                    onEdit = { current?.let(navigateToVersions) },
                    onManage = {
                        backStackViewModel.mainScreen.removeAndNavigateTo(
                            remove = NestedNavKey.VersionSettings::class,
                            screenKey = NormalNavKey.VersionsManager
                        )
                    },
                    onAccounts = {
                        backStackViewModel.mainScreen.navigateTo(
                            screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                            useClassEquality = true
                        )
                    }
                )
            }

            HorizontalDivider()
            StatusBar(
                left = current?.getVersionName() ?: stringResource(R.string.versions_manage_no_versions),
                right = account?.username ?: stringResource(R.string.account_add_new_account)
            )
        }
    }
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun InstanceGrid(
    grouped: Map<InstanceGroup, List<Version>>,
    selected: Version?,
    onSelect: (Version) -> Unit,
    onLaunch: (Version) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (grouped.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.versions_manage_no_versions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyVerticalGrid(
        modifier = modifier,
        columns = GridCells.Adaptive(CellMinWidth),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        grouped.forEach { (group, list) ->
            item(key = "header_${group.name}", span = { GridItemSpan(maxLineSpan) }) {
                GroupHeader(text = stringResource(group.titleRes))
            }
            items(list, key = { "${group.name}_${it.getVersionName()}" }) { version ->
                InstanceCell(
                    version = version,
                    isSelected = selected?.getVersionName() == version.getVersionName(),
                    onClick = { onSelect(version) },
                    onDoubleClick = { onLaunch(version) }
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(8.dp))
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InstanceCell(
    version: Version,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    val highlight = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .clip(shape)
            .background(if (isSelected) highlight else Color.Transparent)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onDoubleClick = onDoubleClick
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VersionIconImage(
            version = version,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(6.dp))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = version.getVersionName(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InstanceSidebar(
    version: Version?,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    onManage: () -> Unit,
    onAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasVersion = version != null && version.isValid()

    Column(
        modifier = modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
        ) {
            VersionIconImage(version = version, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = version?.getVersionName() ?: "-",
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))

        SidebarAction(
            iconRes = R.drawable.ic_play_arrow_filled,
            text = stringResource(R.string.main_launch_game),
            enabled = hasVersion,
            tint = MaterialTheme.colorScheme.primary,
            onClick = onLaunch
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        SidebarAction(
            iconRes = R.drawable.ic_edit_outlined,
            text = stringResource(R.string.generic_edit),
            enabled = version != null,
            onClick = onEdit
        )
        SidebarAction(
            iconRes = R.drawable.ic_folder_outlined,
            text = stringResource(R.string.page_title_version_manage),
            onClick = onManage
        )
        SidebarAction(
            iconRes = R.drawable.ic_person_outlined,
            text = stringResource(R.string.page_title_account_manage),
            onClick = onAccounts
        )
    }
}

@Composable
private fun SidebarAction(
    iconRes: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val color = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .combinedClickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = color
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatusBar(left: String, right: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = left,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = right,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}
