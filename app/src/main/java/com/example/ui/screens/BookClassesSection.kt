package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SchoolClassOption
import com.example.ui.theme.UstadUrduFontFamily

@Composable
fun ClassesGridSection(
    classes: List<SchoolClassOption>,
    bookCountsByGrade: Map<String, Int>,
    isUrduUi: Boolean,
    onClassSelected: (SchoolClassOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stages = listOf(
        Triple(
            if (isUrduUi) "پرائمری (جماعت اول تا پنجم)" else "Primary (Class 1 – 5)",
            classes.filter { it.number in 1..5 },
            Triple(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
            ),
        ),
        Triple(
            if (isUrduUi) "مڈل (جماعت ششم تا ہشتم)" else "Middle (Class 6 – 8)",
            classes.filter { it.number in 6..8 },
            Triple(
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.onTertiaryContainer,
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.24f),
            ),
        ),
        Triple(
            if (isUrduUi) "میٹرک / ہائی (جماعت نہم تا دہم)" else "Matric (Class 9 – 10)",
            classes.filter { it.number in 9..10 },
            Triple(
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.colorScheme.onSecondaryContainer,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
            ),
        ),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        stages.forEach { (stageHeading, stageClasses, palette) ->
            if (stageClasses.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stageHeading,
                        style = if (isUrduUi) {
                            MaterialTheme.typography.titleSmall.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    stageClasses.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { classOption ->
                                val count = bookCountsByGrade[classOption.gradeKey] ?: 0
                                SchoolClassCard(
                                    classOption = classOption,
                                    bookCount = count,
                                    isUrduUi = isUrduUi,
                                    badgeBg = palette.first,
                                    badgeFg = palette.second,
                                    borderColor = palette.third,
                                    onClick = { onClassSelected(classOption) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolClassCard(
    classOption: SchoolClassOption,
    bookCount: Int,
    isUrduUi: Boolean,
    badgeBg: Color,
    badgeFg: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.testTag("class_card_${classOption.number}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${classOption.number}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isUrduUi) classOption.titleUr else classOption.titleEn,
                        style = if (isUrduUi) {
                            MaterialTheme.typography.titleSmall.copy(fontFamily = UstadUrduFontFamily)
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isUrduUi) classOption.titleEn else classOption.titleUr,
                        style = if (isUrduUi) {
                            MaterialTheme.typography.labelSmall
                        } else {
                            MaterialTheme.typography.labelSmall.copy(fontFamily = UstadUrduFontFamily)
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (bookCount > 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isUrduUi) "$bookCount کتب" else "$bookCount ${if (bookCount == 1) "Book" else "Books"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun SelectedClassHeaderCard(
    classOption: SchoolClassOption,
    boardName: String,
    bookCount: Int,
    isUrduUi: Boolean,
    onBack: () -> Unit,
    onUploadForClass: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("class_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to classes",
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${classOption.titleEn} • ${classOption.titleUr}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$boardName • ${if (isUrduUi) classOption.stageUr else classOption.stageEn} • $bookCount ${if (bookCount == 1) "Book" else "Books"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUrduUi) {
                                "${classOption.titleUr} کی درسی کتب"
                            } else {
                                "${classOption.titleEn} Textbooks"
                            },
                            style = if (isUrduUi) {
                                MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily)
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = if (isUrduUi) {
                                "PDF کتاب یا صفحے کی تصویر اپ لوڈ کر کے ڈیجیٹل بنائیں"
                            } else {
                                "Upload a PDF or page photo for ${classOption.titleEn} ($boardName)"
                            },
                            style = if (isUrduUi) {
                                MaterialTheme.typography.bodySmall.copy(fontFamily = UstadUrduFontFamily)
                            } else {
                                MaterialTheme.typography.bodySmall
                            },
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f),
                        )
                    }
                }
                Button(
                    onClick = onUploadForClass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("upload_for_class_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUrduUi) {
                            "${classOption.titleUr} کی کتاب اپ لوڈ کریں"
                        } else {
                            "Upload Book for ${classOption.titleEn}"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
