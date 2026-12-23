package com.example

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.content.*
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.work.*
import androidx.work.ListenableWorker.Result
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val CHANNEL = "pending_tasks"
private fun day(time: Long = System.currentTimeMillis()) =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(time))

internal data class DailyTask(val id: String, val date: String, val title: String, val progress: Int) {
    fun pending(today: String) = progress < 100 && date <= today
    fun encode() = JSONObject().put("date",date).put("title",title).put("progress",progress).toString()
}

private fun Context.taskPrefs(uid: String) = getSharedPreferences("tasks_" + uid, Context.MODE_PRIVATE)
private fun decode(id: String, value: String): DailyTask {
    val json = JSONObject(value)
    return DailyTask(id,json.getString("date"),json.getString("title"),json.getInt("progress"))
}
private fun Context.tasks(uid: String) = taskPrefs(uid).all.map { (id,value) ->
    decode(id,value as String)
}.sortedBy { it.date + it.title }

private fun Context.manager() = getSystemService(NotificationManager::class.java)!!
private fun Context.enabled(): Boolean = manager().areNotificationsEnabled() &&
    (Build.VERSION.SDK_INT < 26 || manager().getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)

private fun Context.schedule(uid: String, task: DailyTask) {
    val work = WorkManager.getInstance(this)
    val tag = "daily:$uid:" + task.id
    if (task.progress == 100) {
        work.cancelUniqueWork(tag)
        return
    }
    val request = PeriodicWorkRequestBuilder<TaskReminder>(1,TimeUnit.HOURS)
        .setInitialDelay(1,TimeUnit.HOURS)
        .setInputData(workDataOf("uid" to uid, "task" to task.id))
        .addTag("daily:$uid").build()
    work.enqueueUniquePeriodicWork(tag, ExistingPeriodicWorkPolicy.KEEP, request)
}

internal fun Context.syncTasks(uid: String) {
    if (Build.VERSION.SDK_INT >= 26) manager().createNotificationChannel(
        NotificationChannel(CHANNEL,"Pending tasks",NotificationManager.IMPORTANCE_DEFAULT))
    tasks(uid).filter { it.progress < 100 }.forEach { schedule(uid,it) }
}

internal fun Context.stopTasks(uid: String) {
    WorkManager.getInstance(this).cancelAllWorkByTag("daily:$uid")
    tasks(uid).forEach { manager().cancel(it.id,1) }
}

class TaskReminder(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx,params) {
    override suspend fun doWork(): Result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        val uid = inputData.getString("uid") ?: return@withContext Result.failure()
        val id = inputData.getString("task") ?: return@withContext Result.failure()
        if ((FirebaseAuth.getInstance().currentUser?.uid ?: com.example.data.LOCAL_PROFILE) != uid || !ctx.enabled()) return@withContext Result.success()
        val raw = ctx.taskPrefs(uid).getString(id,null) ?: return@withContext Result.success()
        val task = decode(id,raw)
        if (task.pending(day())) {
            val intent = Intent(ctx, MainActivity::class.java).apply {
                putExtra("taskDate",task.date)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val open = PendingIntent.getActivity(ctx,id.hashCode(),intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notice = NotificationCompat.Builder(ctx,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("काम बाकी है · " + task.progress + "% पूरा")
                .setContentText(task.title).setContentIntent(open).setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
            try { ctx.manager().notify(id,1,notice) } catch (_: SecurityException) { }
        }
        Result.success()
    }
}

@Composable
internal fun DailyTasks(uid: String, initialDate: String?) {
    val ctx = LocalContext.current
    var today by remember { mutableStateOf(day()) }
    var selected by rememberSaveable(initialDate) { mutableStateOf(initialDate ?: today) }
    var list by remember { mutableStateOf(ctx.tasks(uid)) }
    var title by rememberSaveable(selected) { mutableStateOf("") }
    var enabled by remember { mutableStateOf(ctx.enabled()) }
    var deleting by remember { mutableStateOf<DailyTask?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        enabled = ctx.enabled()
    }
    LifecycleResumeEffect(uid) {
        enabled = ctx.enabled()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val now = day()
            if (selected == today && now != today && title.isBlank()) selected = now
            today = now
            delay(30000)
        }
    }
    fun save(task: DailyTask, remove: Boolean = false) {
        val edit = ctx.taskPrefs(uid).edit()
        if (remove) edit.remove(task.id) else edit.putString(task.id,task.encode())
        edit.apply()
        ctx.manager().cancel(task.id,1)
        ctx.schedule(uid,if (remove) task.copy(progress=100) else task)
        list = ctx.tasks(uid)
    }
    val daily = list.filter { it.date == selected }
    val late = list.filter { it.date < today && it.progress < 100 }
    val average = if (daily.isEmpty()) 0 else daily.sumOf { it.progress } / daily.size
    LazyColumn(Modifier.fillMaxSize(), contentPadding=PaddingValues(16.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween,
                verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={
                    val c = Calendar.getInstance()
                    c.time = SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(selected)!!
                    DatePickerDialog(ctx,{ _,y,m,d ->
                        selected = String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d)
                    },c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
                }) { Text("तारीख  ·  " + selected) }
                TextButton(onClick={ selected=today }) { Text("आज") }
            }
            Text("कुल प्रगति  $average%   ·   ${daily.count { it.progress == 100 }}/${daily.size} पूरे",
                style=MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress={average/100f},modifier=Modifier.fillMaxWidth().padding(vertical=12.dp))
            Text(if (enabled) "अधूरे काम के लिए हर घंटे रिमाइंडर" else "रिमाइंडर बंद हैं",
                style=MaterialTheme.typography.bodySmall)
            if (!enabled) Row {
                if (Build.VERSION.SDK_INT >= 33) TextButton(onClick={
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("अनुमति दें") }
                TextButton(onClick={
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + ctx.packageName)))
                }) { Text("सेटिंग्स") }
            }
            OutlinedTextField(value=title,onValueChange={ title=it.take(120) },
                label={ Text("काम या प्रोजेक्ट का नाम") },singleLine=true,modifier=Modifier.fillMaxWidth())
            Button(onClick={
                save(DailyTask(UUID.randomUUID().toString(),selected,title.trim(),0))
                title=""
            },enabled=title.isNotBlank(),modifier=Modifier.fillMaxWidth()) { Text("+ काम जोड़ें") }
            if (daily.isEmpty()) Text("इस तारीख पर कोई काम नहीं है।")
        }
        items(daily,key={it.id}) { task ->
            var value by remember(task.progress) { mutableFloatStateOf(task.progress.toFloat()) }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(task.title,style=MaterialTheme.typography.titleMedium)
                    Text("${value.roundToInt()}% पूरा")
                    Slider(value=value,onValueChange={ value=it },valueRange=0f..100f,steps=99,
                        onValueChangeFinished={ save(task.copy(progress=value.roundToInt())) })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                        TextButton(onClick={ deleting=task }) { Text("हटाएँ") }
                        FilledTonalButton(onClick={ save(task.copy(progress=if(task.progress==100) 0 else 100)) }) {
                            Text(if(task.progress==100) "फिर खोलें" else "पूरा हुआ")
                        }
                    }
                }
            }
        }
        if (selected == today && late.isNotEmpty()) {
            item { Text("पिछले दिनों के अधूरे काम",style=MaterialTheme.typography.titleMedium) }
            items(late) { task ->
                TextButton(onClick={ selected=task.date }) { Text("${task.date} · ${task.title} · ${task.progress}%") }
            }
        }
    }
    deleting?.let { task ->
        AlertDialog(onDismissRequest={ deleting=null },title={ Text("काम हटाएँ?") },text={ Text(task.title) },
            confirmButton={ TextButton(onClick={ save(task,true); deleting=null }) { Text("हटाएँ") } },
            dismissButton={ TextButton(onClick={ deleting=null }) { Text("रद्द करें") } })
    }
}
