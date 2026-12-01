package com.debloat.hyperos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.data.dao.SessionWithLogs
import com.debloat.hyperos.data.entity.ActionLogEntity
import com.debloat.hyperos.ui.theme.DebloatTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<SessionWithLogs>,
    onBack: () -> Unit,
    onRollbackSession: (sessionId: Long) -> Unit,
    onClearHistory: () -> Unit
) {
    BackHandler { onBack() }
    val colors = DebloatTheme.colors

    var rollbackTargetSession by remember { mutableStateOf<SessionWithLogs?>(null) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = colors.onSurfacePrimary
                    )
                }

                Text(
                    text = stringResource(R.string.history_title),
                    color = colors.onSurfacePrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )

                if (sessions.isNotEmpty()) {
                    IconButton(onClick = { showClearConfirmDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.history_clear_title),
                            tint = colors.onSurfaceSecondary
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.history_empty),
                    color = colors.onSurfaceSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = sessions,
                    key = { it.session.sessionId }
                ) { sessionWithLogs ->
                    SessionCard(
                        sessionWithLogs = sessionWithLogs,
                        onRollbackClick = { rollbackTargetSession = sessionWithLogs }
                    )
                }
            }
        }
    }

    rollbackTargetSession?.let { sessionWithLogs ->
        val successLogs = sessionWithLogs.logs.filter { it.isSuccess }
        AlertDialog(
            onDismissRequest = { rollbackTargetSession = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surfaceContainer,
            title = {
                Text(
                    text = stringResource(R.string.rollback_dialog_title),
                    color = colors.onSurfacePrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.rollback_dialog_message, successLogs.size),
                    color = colors.onSurfaceSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = sessionWithLogs.session.sessionId
                        rollbackTargetSession = null
                        onRollbackSession(id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    )
                ) {
                    Text(stringResource(R.string.dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { rollbackTargetSession = null }) {
                    Text(
                        text = stringResource(R.string.dialog_cancel),
                        color = colors.onSurfaceSecondary
                    )
                }
            }
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surfaceContainer,
            title = {
                Text(
                    text = stringResource(R.string.history_clear_title),
                    color = colors.onSurfacePrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.history_clear_message),
                    color = colors.onSurfaceSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    )
                ) {
                    Text(stringResource(R.string.dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(
                        text = stringResource(R.string.dialog_cancel),
                        color = colors.onSurfaceSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun SessionCard(
    sessionWithLogs: SessionWithLogs,
    onRollbackClick: () -> Unit
) {
    val colors = DebloatTheme.colors
    val session = sessionWithLogs.session
    var expanded by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val formattedDate = remember(session.timestamp) { dateFormat.format(Date(session.timestamp)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerLow, RoundedCornerShape(16.dp))
            .border(1.dp, colors.outlineSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = session.title,
                        color = colors.onSurfacePrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (session.isRolledBack) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.history_rolled_back_badge),
                            color = colors.neutralBadgeContent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .background(colors.neutralBadgeContainer, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$formattedDate • ${stringResource(R.string.history_session_summary, session.successCount, session.totalCount)}",
                    color = colors.onSurfaceSecondary,
                    fontSize = 12.sp
                )
            }

            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.onSurfaceSecondary
                )
            }
        }

        if (!session.isRolledBack && session.successCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRollbackClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(19.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.history_rollback_action),
                    color = colors.primaryAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                HorizontalDivider(color = colors.dividerSubtle)
                Spacer(modifier = Modifier.height(8.dp))
                sessionWithLogs.logs.forEach { log ->
                    ActionLogRow(log = log)
                }
            }
        }
    }
}

@Composable
private fun ActionLogRow(log: ActionLogEntity) {
    val colors = DebloatTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (log.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
            contentDescription = null,
            tint = if (log.isSuccess) colors.safeContent else colors.unsafeContent,
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${log.appLabel} (${log.packageName})",
                color = colors.onSurfacePrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${log.actionType} • ${log.previousState} -> ${log.newState}",
                color = colors.onSurfaceSecondary,
                fontSize = 11.sp
            )
            if (!log.errorMessage.isNullOrBlank()) {
                Text(
                    text = log.errorMessage,
                    color = colors.unsafeContent,
                    fontSize = 11.sp
                )
            }
        }
    }
}
