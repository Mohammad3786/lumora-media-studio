package com.lumora.media.ui.screens.vault

import android.net.Uri
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.lumora.media.data.db.LumoraDatabase
import com.lumora.media.data.db.VaultItemEntity
import com.lumora.media.data.prefs.UserSettings
import com.lumora.media.data.repository.FileBrowserRepository
import com.lumora.media.files.FileUtils
import com.lumora.media.ui.components.EmptyStateCard
import com.lumora.media.ui.theme.LumoraCoral
import com.lumora.media.ui.theme.LumoraCyan
import com.lumora.media.ui.theme.LumoraEmerald
import com.lumora.media.ui.theme.LumoraViolet
import com.lumora.media.util.FormatUtils
import com.lumora.media.util.VaultCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun PrivateVaultScreen(
    db: LumoraDatabase,
    fileRepo: FileBrowserRepository,
    settings: UserSettings,
    onSavePinHash: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by db.vaultDao().observeItems().collectAsState(initial = emptyList())
    val vaultDir = remember { File(context.filesDir, "vault").apply { mkdirs() } }

    var unlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var authMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val name = fileRepo.resolveDisplayName(uri)
                    val size = fileRepo.resolveSize(uri)
                    val mime = context.contentResolver.getType(uri) ?: FileUtils.guessMimeType(name)
                    val id = UUID.randomUUID().toString()
                    val encFile = File(vaultDir, "$id.enc")
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            VaultCrypto.encryptToFile(input, encFile)
                        } ?: error("Cannot read selected file")
                    }
                    db.vaultDao().insert(
                        VaultItemEntity(
                            id = id,
                            originalName = name,
                            originalMimeType = mime,
                            encryptedFileName = encFile.name,
                            size = size
                        )
                    )
                    statusMessage = "Encrypted & locked $name"
                }.onFailure {
                    statusMessage = "Vault import failed: ${it.message}"
                }
            }
        }
    }

    fun launchBiometric() {
        val activity = context as? FragmentActivity ?: return
        val bm = BiometricManager.from(context)
        val isApi30Plus = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R
        val authenticators = if (isApi30Plus) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
        val canAuth = bm.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            authMessage = "Biometrics unavailable — use PIN below"
            return
        }
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlocked = true
                    authMessage = null
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authMessage = errString.toString()
                }
            }
        )
        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Lumora Private Vault")
            .setSubtitle("Access your AES-256 encrypted files")
        if (isApi30Plus) {
            infoBuilder.setAllowedAuthenticators(authenticators)
        } else {
            infoBuilder.setNegativeButtonText("Use PIN")
        }
        prompt.authenticate(infoBuilder.build())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Private Vault", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (unlocked) {
                IconButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Encrypt & add file", tint = LumoraCyan)
                }
            }
        }

        if (!unlocked) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(76.dp).clip(CircleShape).background(LumoraViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = LumoraViolet, modifier = Modifier.size(38.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("AES-256 Encrypted Vault", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Files are encrypted using Android Keystore keys and never backed up.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { launchBiometric() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LumoraViolet)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock with Biometrics")
                }
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8) pinInput = it },
                    label = { Text(if (settings.vaultPinHash.isEmpty()) "Set backup PIN (min 4 digits)" else "Enter Vault PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (pinInput.length < 4) {
                            authMessage = "PIN must be at least 4 characters"
                        } else if (settings.vaultPinHash.isEmpty()) {
                            onSavePinHash(VaultCrypto.hashPin(pinInput))
                            unlocked = true
                            authMessage = null
                        } else if (VaultCrypto.hashPin(pinInput) == settings.vaultPinHash) {
                            unlocked = true
                            authMessage = null
                        } else {
                            authMessage = "Incorrect PIN"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(if (settings.vaultPinHash.isEmpty()) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (settings.vaultPinHash.isEmpty()) "Set PIN & Unlock" else "Unlock with PIN")
                }
                authMessage?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = LumoraCoral, style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
            statusMessage?.let {
                Surface(color = LumoraEmerald.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth()) {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = LumoraEmerald, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
            if (items.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Lock,
                    title = "Vault Is Empty",
                    subtitle = "Tap + to encrypt and store private PDFs, documents, videos, or music inside your hardware-backed vault.",
                    actionLabel = "Add Private File",
                    onAction = { importLauncher.launch(arrayOf("*/*")) }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = LumoraEmerald)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.originalName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${FormatUtils.formatFileSize(item.size)} • Encrypted", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        runCatching {
                                            val tmpDir = File(context.cacheDir, "vault_tmp").apply { mkdirs() }
                                            val safeName = FormatUtils.sanitizeFileName(item.originalName)
                                            val cacheOut = File(tmpDir, safeName)
                                            withContext(Dispatchers.IO) {
                                                VaultCrypto.decryptToFile(File(vaultDir, item.encryptedFileName), cacheOut)
                                            }
                                            FileUtils.shareUri(context, Uri.fromFile(cacheOut), item.originalMimeType, "Export Decrypted Copy")
                                        }.onFailure { statusMessage = "Decrypt error: ${it.message}" }
                                    }
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Decrypt & share", tint = LumoraCyan)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { File(vaultDir, item.encryptedFileName).delete() }
                                        db.vaultDao().delete(item.id)
                                        statusMessage = "Deleted ${item.originalName}"
                                    }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = LumoraCoral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
