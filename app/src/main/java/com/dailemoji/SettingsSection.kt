package com.dailemoji
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
@Composable internal fun SettingsSection(icon:String,title:String,subtitle:String,content:@Composable ColumnScope.()->Unit){
    var expanded by rememberSaveable{mutableStateOf(false)}
    Card(Modifier.fillMaxWidth()){
        Column{
            Row(Modifier.fillMaxWidth().clickable{expanded=!expanded}.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
                Text(icon,fontSize=24.sp);Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleMedium);Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                Text(if(expanded)"⌃" else "⌄",fontSize=22.sp)
            }
            if(expanded){HorizontalDivider();Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)}
        }
    }
}
