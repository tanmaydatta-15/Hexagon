/*
 * OneCraft — Offline Document Templates Gallery (100% Structured WYSIWYG Rich Documents)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Categories: Resume, Education, Business, Letter — ZERO raw Markdown syntax.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

enum class TemplateCategory(val label: String) {
    RESUME("Resume"),
    EDUCATION("Education"),
    BUSINESS("Business"),
    LETTER("Letter")
}

data class OfflineDocTemplate(
    val id: String,
    val title: String,
    val category: TemplateCategory,
    val subtitle: String,
    val accentColorHex: Long,
    val starterDocumentTitle: String,
    val starterDocument: RichDocDocument
)

object OfflineTemplatesCatalog {

    val allTemplates: List<OfflineDocTemplate> = listOf(
        OfflineDocTemplate(
            id = "modern_resume",
            title = "Modern Resume",
            category = TemplateCategory.RESUME,
            subtitle = "Clean ATS-ready layout with highlighted skills table",
            accentColorHex = 0xFF2563EB,
            starterDocumentTitle = "Modern_Resume",
            starterDocument = RichDocDocument(
                title = "Modern Resume",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.TITLE,
                        spans = listOf(RichDocSpan("Tanmay Datta", RichSpanStyle(bold = true, textColorHex = 0xFF0F172A)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(
                            RichDocSpan("Android & Systems Engineer", RichSpanStyle(bold = true, textColorHex = 0xFF2563EB)),
                            RichDocSpan("  •  Bengaluru, India  •  github.com/tanmaydatta-15")
                        )
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Professional Summary", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(
                            RichDocSpan("Engineer focused on offline-first mobile architecture, Jetpack Compose UI systems, hardware media pipelines, and local document engines.")
                        )
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Core Technical Matrix", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.TABLE,
                        tableRows = listOf(
                            listOf("Domain", "Stack & Tools", "Experience"),
                            listOf("Mobile UI", "Kotlin, Jetpack Compose, Material 3", "5+ Years"),
                            listOf("Media & Docs", "Media3, FFmpeg, PDFBox, ML Kit OCR", "4+ Years")
                        )
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Key Highlights", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.BULLET,
                        spans = listOf(RichDocSpan("Architected unified offline media & document workstation with zero telemetry."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.BULLET,
                        spans = listOf(RichDocSpan("Built multi-format OOXML (.docx, .xlsx, .pptx) and PDF annotation suite."))
                    )
                )
            )
        ),
        OfflineDocTemplate(
            id = "executive_cv",
            title = "Executive CV",
            category = TemplateCategory.RESUME,
            subtitle = "Two-section leadership CV with verified deliverables",
            accentColorHex = 0xFF1D4ED8,
            starterDocumentTitle = "Executive_CV",
            starterDocument = RichDocDocument(
                title = "Executive CV",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.TITLE,
                        spans = listOf(RichDocSpan("Executive Curriculum Vitae", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Leadership & Impact", RichSpanStyle(bold = true, textColorHex = 0xFF1D4ED8)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.BULLET,
                        spans = listOf(RichDocSpan("Led cross-functional mobile platform initiatives serving offline users."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.CHECKLIST,
                        checked = true,
                        spans = listOf(RichDocSpan("Published open-source GPL-3.0 Android workspace suite"))
                    )
                )
            )
        ),
        OfflineDocTemplate(
            id = "cornell_notes",
            title = "Cornell Study Notes",
            category = TemplateCategory.EDUCATION,
            subtitle = "Structured cues, class summary & revision checklist",
            accentColorHex = 0xFF7C3AED,
            starterDocumentTitle = "Cornell_Notes",
            starterDocument = RichDocDocument(
                title = "Cornell Study Notes",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.TITLE,
                        spans = listOf(RichDocSpan("Lecture Topic & Date", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Key Concepts & Definitions", RichSpanStyle(bold = true, textColorHex = 0xFF7C3AED)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.TABLE,
                        tableRows = listOf(
                            listOf("Cue / Question", "Detailed Explanation"),
                            listOf("Primary Principle", "Core concept summary in clear visual words."),
                            listOf("Real Application", "Example problem and step-by-step verification.")
                        )
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Revision Checklist", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.CHECKLIST,
                        checked = false,
                        spans = listOf(RichDocSpan("Review summary within 24 hours"))
                    ),
                    RichDocBlock(
                        type = RichBlockType.CHECKLIST,
                        checked = false,
                        spans = listOf(RichDocSpan("Solve practice problem set"))
                    )
                )
            )
        ),
        OfflineDocTemplate(
            id = "lab_report",
            title = "Science Lab Report",
            category = TemplateCategory.EDUCATION,
            subtitle = "Hypothesis, observations table & verified conclusion",
            accentColorHex = 0xFF9333EA,
            starterDocumentTitle = "Lab_Report",
            starterDocument = RichDocDocument(
                title = "Science Lab Report",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.TITLE,
                        spans = listOf(RichDocSpan("Experiment Report", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Objective & Hypothesis", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("State the measurable hypothesis and controlled variables for this experiment."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Measurements", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.TABLE,
                        tableRows = listOf(
                            listOf("Trial", "Input Value", "Measured Output"),
                            listOf("Trial 1", "10.0 units", "24.5 units"),
                            listOf("Trial 2", "20.0 units", "49.1 units")
                        )
                    )
                )
            )
        ),
        OfflineDocTemplate(
            id = "project_proposal",
            title = "Project Proposal",
            category = TemplateCategory.BUSINESS,
            subtitle = "Scope, milestone timeline table & deliverables",
            accentColorHex = 0xFF059669,
            starterDocumentTitle = "Project_Proposal",
            starterDocument = RichDocDocument(
                title = "Project Proposal",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.TITLE,
                        spans = listOf(RichDocSpan("Quarterly Project Proposal", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Executive Scope", RichSpanStyle(bold = true, textColorHex = 0xFF059669)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("Outline deliverables, technical constraints, and offline launch milestones."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.TABLE,
                        tableRows = listOf(
                            listOf("Phase", "Owner", "Target Status"),
                            listOf("Phase 1: Core Engine", "Engineering", "Completed"),
                            listOf("Phase 2: QA & Release", "Product QA", "Scheduled")
                        )
                    )
                )
            )
        ),
        OfflineDocTemplate(
            id = "meeting_minutes",
            title = "Meeting Minutes",
            category = TemplateCategory.BUSINESS,
            subtitle = "Attendees, decisions & interactive action items",
            accentColorHex = 0xFF0D9488,
            starterDocumentTitle = "Meeting_Minutes",
            starterDocument = RichDocDocument(
                title = "Meeting Minutes",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.TITLE,
                        spans = listOf(RichDocSpan("Weekly Sync Minutes", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Key Decisions", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.BULLET,
                        spans = listOf(RichDocSpan("Finalized offline milestone release criteria."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Action Items", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.CHECKLIST,
                        checked = false,
                        spans = listOf(RichDocSpan("Publish verified release notes and APK build"))
                    ),
                    RichDocBlock(
                        type = RichBlockType.CHECKLIST,
                        checked = false,
                        spans = listOf(RichDocSpan("Share architecture summary with team"))
                    )
                )
            )
        ),
        OfflineDocTemplate(
            id = "cover_letter",
            title = "Cover Letter",
            category = TemplateCategory.LETTER,
            subtitle = "Polished application letter ready for PDF export",
            accentColorHex = 0xFFE11D48,
            starterDocumentTitle = "Cover_Letter",
            starterDocument = RichDocDocument(
                title = "Cover Letter",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.H2,
                        spans = listOf(RichDocSpan("Dear Hiring Committee,", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("I am writing to express my strong interest in joining your engineering team. Over the past several years, I have delivered reliable, offline-capable Android software engineered for speed and clarity."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("Thank you for your time and consideration. I look forward to discussing how my experience aligns with your goals."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("Sincerely,\nTanmay Datta", RichSpanStyle(bold = true)))
                    )
                )
            )
        ),
        OfflineDocTemplate(
            id = "formal_letter",
            title = "Formal Letter",
            category = TemplateCategory.LETTER,
            subtitle = "Official correspondence header, body & sign-off",
            accentColorHex = 0xFFEA580C,
            starterDocumentTitle = "Formal_Letter",
            starterDocument = RichDocDocument(
                title = "Formal Letter",
                blocks = listOf(
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        alignment = DocTextAlign.RIGHT,
                        spans = listOf(RichDocSpan("Date: December 4, 2026", RichSpanStyle(italic = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.H3,
                        spans = listOf(RichDocSpan("Subject: Official Correspondence", RichSpanStyle(bold = true)))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("To Whom It May Concern,"))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("Please find the enclosed details regarding our request. Do not hesitate to reach out if any additional documentation is required."))
                    ),
                    RichDocBlock(
                        type = RichBlockType.PARAGRAPH,
                        spans = listOf(RichDocSpan("Best regards,\nAuthor Name", RichSpanStyle(bold = true)))
                    )
                )
            )
        )
    )
}
