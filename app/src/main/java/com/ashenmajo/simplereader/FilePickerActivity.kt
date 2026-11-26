package com.ashenmajo.simplereader

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ashenmajo.simplereader.ui.theme.简阅Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class FilePickerActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            简阅Theme {
                FilePickerPage(
                    {file->
                        setResult(
                            Activity.RESULT_OK,
                            Intent().putStringArrayListExtra(
                                "EXTRA_PATHS", ArrayList(file.map { it.absolutePath })
                            )
                        )
                        finish()
                    }
                )
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePickerPage(pickFile:(List<File>)-> Unit) {
    val context= LocalContext.current

    var granted by remember { mutableStateOf(checkAllFilesPermission()) }
    var currentFolder by remember { mutableStateOf(Environment.getExternalStorageDirectory())}
    var entries by remember { mutableStateOf(emptyList<File>()) }
    val selected = remember { mutableStateListOf<File>() }
    val scrollBehavior= TopAppBarDefaults.pinnedScrollBehavior()
    var isSelectAll by remember { mutableStateOf(false) }
    val lifecycleOwner= LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (checkAllFilesPermission()){
                    granted=true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    LaunchedEffect(currentFolder,granted){
        entries=if (granted){
            withContext(Dispatchers.IO){
                currentFolder.listFiles()
                    ?.asSequence()
                    ?.filter { it.name.firstOrNull()!='.' }
                    ?.filter {
                        it.isDirectory || it.extension.equals("epub",true)||it.extension.equals("txt",true)}
                    ?.sortedWith(
                        compareBy (
                            {!it.isDirectory},
                            {it.name.lowercase()}
                        )
                    )
                    ?.toList()
                    ?:emptyList()
            }
        }else {
            emptyList()
        }
    }
    fun returnFolder(){
        currentFolder=currentFolder.parentFile
    }
    BackHandler {
        if (currentFolder.path!= Environment.getExternalStorageDirectory().absolutePath) {
            returnFolder()
        }else{
            (context as Activity).finish()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior=scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor =if (isSelectAll) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    scrolledContainerColor =if (!isSelectAll) MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp) else MaterialTheme.colorScheme.primaryContainer
                ),
                title = {
                    Column {
                        Text(
                            currentFolder.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            currentFolder.path,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                },
                navigationIcon = {
                    if (isSelectAll) {
                        IconButton(
                            onClick = {
                                isSelectAll=false
                            }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "关闭")
                        }
                    }else{
                        IconButton(
                            onClick = { (context as Activity).finish() }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    }
                },
                actions = {
                    val allFiles = entries.filter { it.isFile }
                    if (isSelectAll) {
                        IconButton(
                            onClick = {

                                if (selected.size == allFiles.size) {
                                    selected.clear()
                                } else {
                                    selected.clear()
                                    selected.addAll(allFiles)
                                }
                            }
                        ) {
                            Icon(
                                painterResource(R.drawable.select_all),
                                contentDescription = "全选"
                            )
                        }
                    }
                    if (selected.isNotEmpty()) {
                        Button(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .height(36.dp),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            onClick = {
                                pickFile(selected.toList())
                            }
                        ) {
                            Icon(
                                painterResource(R.drawable.check),
                                contentDescription = "导入",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "导入",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            )

        },
    ){p->
        if (!granted){
            Column(
                modifier = Modifier.fillMaxSize()
                    .padding(p),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "需要⌈所有访问文件⌋才能浏览本机文件",
                    textAlign = TextAlign.Center,
                    modifier = Modifier,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                "package:${context.packageName}".toUri()
                            )
                            context.startActivity(intent)

                        } else {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            context.startActivity(intent)
                        }
                    }
                ){
                    Text(
                        "去获取权限",
                    )
                }
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(p)
        ){
            item {
                ListItem(
                    headlineContent = {
                        Text("...")
                    },
                    Modifier.clickable {
                        if (currentFolder.path!= Environment.getExternalStorageDirectory().absolutePath)
                             returnFolder()
                    }
                )
                //HorizontalDivider()
            }
            items(entries){file->
                val checked = selected.contains(file)
                val orderNum=if (checked) selected.indexOf(file)+1 else 0
                val rowColor = if (checked) {
                    MaterialTheme.colorScheme.secondaryContainer
                }
                else{
                    MaterialTheme.colorScheme.surface
                }
                ListItem(
                    leadingContent = {
                        Icon(
                            if (file.isDirectory) painterResource(R.drawable.directory) else painterResource(R.drawable.file),
                            contentDescription = "文件图标",
                            modifier = Modifier.size(32.dp),
                            tint =MaterialTheme.colorScheme.primary
                        )
                        //Spacer(modifier = Modifier.width(12.dp))
                    },
                    headlineContent = {
                        Text(
                            file.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    supportingContent =if (file.isDirectory){
                        null
                    }else{
                        {
                            Text(convertTime(file.lastModified())+"\t\t"+convertSize(file.length()))
                        }
                    },
                    trailingContent = {
                            AnimatedVisibility(
                                visible =checked,
                                enter = scaleIn(animationSpec = tween(durationMillis = 250)) + fadeIn(),
                                exit = scaleOut(animationSpec = tween(durationMillis = 200)) + fadeOut()
                            )
                            {
                                Text(
                                    orderNum.toString(),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                    },
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            if (file.isDirectory){
                                currentFolder=file
                            }else  {
                                if (checked){
                                    selected.remove(file)
                                }
                                else {
                                    selected.add(file)
                                }
                            }
                        },
                        onLongClick = {
                            if (file.isFile)
                                isSelectAll=true
                                if (!checked&&file.isFile)
                                    selected.add(file)
                        }
                    ),
                        colors = ListItemDefaults.colors(
                            containerColor = rowColor,
                            headlineColor = if (checked) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            leadingIconColor = if (checked) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.primary
                        )
                )
            }
        }
    }
}

fun checkAllFilesPermission(): Boolean{
    return if (Build.VERSION.SDK_INT>=Build.VERSION_CODES.R){
        Environment.isExternalStorageManager()
    }else{
        true
    }
}
fun convertTime(timestamp: Long): String{
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
}
fun convertSize(fileLength: Long): String{
    val kb = fileLength / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0

    if (fileLength < 1024.0) {
        return "$fileLength B"
    }
    if (kb < 1024) {
        return String.format(Locale.getDefault(), "%.1fKB", kb)
    }
    if (mb<1024) {
        return String.format(Locale.getDefault(), "%.1fMB", mb)
    }
    return String.format(Locale.getDefault(), "%.1fGB", gb)
}