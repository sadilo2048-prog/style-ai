package com.styleai.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import java.io.File
import java.util.UUID

private val Ink = Color(0xFF111111)
private val Panel = Color(0xFF1D1D1D)
private val Gold = Color(0xFFD6B36A)
private val Cream = Color(0xFFF3EBDD)
private val Muted = Color(0xFFAAA49A)

data class Garment(val id: String, val path: String, val category: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StyleAiApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyleAiApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("style_ai", 0) }
    var garments by remember { mutableStateOf(loadGarments(prefs)) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var occasion by remember { mutableStateOf("Everyday") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        uris.forEach { uri ->
            val saved = saveImage(context, uri)
            if (saved != null) {
                garments = garments + Garment(UUID.randomUUID().toString(), saved, "Unsorted")
            }
        }
        storeGarments(prefs, garments)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            background = Ink,
            surface = Panel,
            onPrimary = Ink,
            onBackground = Cream,
            onSurface = Cream
        )
    ) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Cream) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Style, null) },
                        label = { Text("Style") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Checkroom, null) },
                        label = { Text("Wardrobe") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Favorite, null) },
                        label = { Text("Saved") }
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(24.dp))
                Text("STYLE AI", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text(
                    if (selectedTab == 1) "Your wardrobe" else if (selectedTab == 2) "Saved looks" else "Dress with confidence",
                    color = Cream, fontSize = 29.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (selectedTab == 1) "A private home for the pieces you own."
                    else if (selectedTab == 2) "Your favourite combinations will live here."
                    else "A little inspiration for what to wear today.",
                    color = Muted, fontSize = 14.sp
                )
                Spacer(Modifier.height(22.dp))

                when (selectedTab) {
                    1 -> WardrobeScreen(garments, onAdd = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, onDelete = { item ->
                        File(item.path).delete()
                        garments = garments.filterNot { it.id == item.id }
                        storeGarments(prefs, garments)
                    })
                    2 -> EmptySavedScreen()
                    else -> {
                        Text("CHOOSE AN OCCASION", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Everyday", "Work", "Date", "Party").forEach { label ->
                                FilterChip(
                                    selected = occasion == label,
                                    onClick = { occasion = label },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Gold,
                                        selectedLabelColor = Ink,
                                        labelColor = Cream
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Panel),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(20.dp)) {
                                Text("YOUR DAILY EDIT", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                Spacer(Modifier.height(12.dp))
                                Text("Build your look.", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Add the clothes you own to your wardrobe. Style AI will be ready to help you create combinations from your own pieces.",
                                    color = Muted, fontSize = 14.sp, lineHeight = 21.sp
                                )
                                Spacer(Modifier.height(18.dp))
                                Button(
                                    onClick = {
                                        selectedTab = 1
                                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add clothes")
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("WARDROBE SNAPSHOT", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(garments.size.toString() + " pieces saved", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        Text("Your photos are stored on this device.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun WardrobeScreen(
    garments: List<Garment>,
    onAdd: () -> Unit,
    onDelete: (Garment) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(garments.size.toString() + " items", color = Muted, modifier = Modifier.weight(1f))
        Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) {
            Icon(Icons.Default.Add, null)
            Text(" Add")
        }
    }
    Spacer(Modifier.height(14.dp))
    if (garments.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Checkroom, null, tint = Gold, modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(12.dp))
                Text("Your wardrobe is waiting", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Tap Add to upload your first clothing photos.", color = Muted, fontSize = 13.sp)
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(garments, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column {
                        AndroidView(
                            factory = { viewContext ->
                                ImageView(viewContext).apply {
                                    scaleType = ImageView.ScaleType.CENTER_CROP
                                }
                            },
                            update = { imageView ->
                                imageView.setImageURI(Uri.fromFile(File(item.path)))
                            },
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.category, color = Cream, modifier = Modifier.weight(1f), fontSize = 13.sp)
                            IconButton(onClick = { onDelete(item) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = Muted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptySavedScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Favorite, null, tint = Gold, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("No saved looks yet", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Your favourite outfits will appear here.", color = Muted, fontSize = 13.sp)
        }
    }
}

fun saveImage(context: android.content.Context, uri: Uri): String? {
    return try {
        val folder = File(context.filesDir, "wardrobe")
        if (!folder.exists()) folder.mkdirs()
        val destination = File(folder, UUID.randomUUID().toString() + ".jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        if (destination.exists() && destination.length() > 0) destination.absolutePath else null
    } catch (_: Exception) {
        null
    }
}

fun loadGarments(prefs: android.content.SharedPreferences): List<Garment> {
    val raw = prefs.getString("items", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return raw.split("\n").mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size == 3 && File(parts[1]).exists()) Garment(parts[0], parts[1], parts[2]) else null
    }
}

fun storeGarments(prefs: android.content.SharedPreferences, items: List<Garment>) {
    val raw = items.joinToString("\n") { it.id + "|" + it.path + "|" + it.category }
    prefs.edit().putString("items", raw).apply()
}
