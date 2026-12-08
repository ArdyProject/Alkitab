package com.alkitab.ardy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class TutorialStep(
    val uiTarget: String,
    val title: String,
    val description: String,
    val alignTop: Boolean
)

private val TUTORIAL_STEPS = listOf(
    TutorialStep(
        uiTarget = "Bar Atas · Pemilih Terjemahan",
        title = "1. Pilih 3 Terjemahan Offline",
        description = "Ketuk chip TB (Terjemahan Baru), TL (Terjemahan Lama), atau BTO (Bahasa Batak Toba) di bar atas untuk berganti bahasa secara instan tanpa internet.",
        alignTop = true
    ),
    TutorialStep(
        uiTarget = "Bar Atas · Pemilih Kitab & Pasal",
        title = "2. Navigasi 66 Kitab & Pasal",
        description = "Ketuk nama Kitab & Pasal di kanan atas untuk memilih Perjanjian Lama, Perjanjian Baru, atau langsung melompat ke pasal tertentu.",
        alignTop = true
    ),
    TutorialStep(
        uiTarget = "Area Baca Ayat · Tengah Layar",
        title = "3. Gestur 2 Jari Perbesar Huruf",
        description = "Cubit layar dengan 2 jari (pinch-to-zoom) pada area ayat untuk memperbesar atau memperkecil ukuran font sesuai kenyamanan mata Anda.",
        alignTop = false
    ),
    TutorialStep(
        uiTarget = "Ketuk Ayat Mana Saja",
        title = "4. Garis Bawahi Ayat Agar Diingat",
        description = "Ketuk ayat yang berkesan untuk memberi garis bawah berwarna, menambahkan catatan doa/renungan, dan menyimpannya di tab Ditandai.",
        alignTop = false
    ),
    TutorialStep(
        uiTarget = "Menu Bawah · Riwayat, Bahasa & Setelan",
        title = "5. Tema Kustom, Bahasa & Pengingat",
        description = "Atur warna background, teks, dan warna garis bawah sesuka hati di Setelan. Anda juga bisa mengunduh bahasa tambahan, melihat Riwayat, dan menyalakan Pengingat Baca harian.",
        alignTop = false
    )
)

@Composable
fun TutorialOverlay(onFinish: () -> Unit) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = TUTORIAL_STEPS[stepIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(20.dp),
        contentAlignment = if (step.alignTop) Alignment.TopCenter else Alignment.BottomCenter
    ) {
        Surface(
            color = Color(0xFF1A1613),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFD97706)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = step.uiTarget,
                        color = Color(0xFFD97706),
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${stepIndex + 1} / ${TUTORIAL_STEPS.size}",
                        color = Color(0xFFA8A29E),
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Text(
                    text = step.title,
                    color = Color(0xFFF4EFE6),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = step.description,
                    color = Color(0xFFD6D3CD),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onFinish) {
                        Text("Lewati", color = Color(0xFFA8A29E))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (stepIndex > 0) {
                            OutlinedButton(
                                onClick = { stepIndex-- },
                                border = BorderStroke(1.dp, Color(0xFF44403C))
                            ) {
                                Text("Kembali", color = Color(0xFFF4EFE6))
                            }
                        }
                        Button(
                            onClick = {
                                if (stepIndex < TUTORIAL_STEPS.lastIndex) {
                                    stepIndex++
                                } else {
                                    onFinish()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD97706),
                                contentColor = Color(0xFF171412)
                            )
                        ) {
                            Text(
                                text = if (stepIndex < TUTORIAL_STEPS.lastIndex) "Lanjut" else "Mulai Baca",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
