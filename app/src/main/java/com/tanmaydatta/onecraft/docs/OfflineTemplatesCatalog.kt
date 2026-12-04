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
    val subtitle: String,
    val category: TemplateCategory,
    val accentColorHex: Long,
    val previewLines: List<String>,
    val starterDocumentTitle: String,
    val starterMarkdown: String
)

object OfflineTemplatesCatalog {

    val allTemplates: List<OfflineDocTemplate> = listOf(
        // RESUME
        OfflineDocTemplate(
            id = "res_modern_eng",
            title = "Modern Software Engineer",
            subtitle = "Clean ATS-ready 1-page resume",
            category = TemplateCategory.RESUME,
            accentColorHex = 0xFF2563EB,
            previewLines = listOf("YOUR NAME", "Android & Systems Engineer", "• Built offline-first Compose apps", "• Reduced APK footprint by 68%"),
            starterDocumentTitle = "Modern_Resume",
            starterMarkdown = """
# YOUR FULL NAME
**Senior Software Engineer** • City, Country • email@example.com • github.com/username

## Summary
Results-driven engineer with 5+ years of experience building fast, offline-first mobile and backend software. Passionate about clean architecture, performance profiling, and privacy-respecting UX.

## Experience
### Lead Mobile Engineer — Studio Labs (2023 – Present)
- Architected Jetpack Compose + Room offline workspace serving 100k+ local documents
- Cut release binary size from 110 MB to 34 MB through ABI targeting and R8 optimization
- Designed hardware-accelerated media pipelines with zero runtime crashes

### Software Engineer — Core Systems (2020 – 2023)
- Delivered cross-platform document parsers and automated test suites with 95% pass reliability
- Mentored 4 engineers on Kotlin Coroutines, Compose state management, and CI automation

## Education
**B.Tech in Computer Science** — State Institute of Technology (2016 – 2020)

## Skills
Kotlin • Jetpack Compose • Android Media3 • SQL/Room • PDF/OOXML • Git • Rust
            """.trimIndent()
        ),
        OfflineDocTemplate(
            id = "res_minimal_cv",
            title = "Executive Minimal CV",
            subtitle = "Structured leadership & product profile",
            category = TemplateCategory.RESUME,
            accentColorHex = 0xFF0F766E,
            previewLines = listOf("ALEX JORDAN", "Product & Operations Lead", "• Scaled regional operations 3x", "• MBA, Strategy & Finance"),
            starterDocumentTitle = "Executive_CV",
            starterMarkdown = """
# ALEX JORDAN
**Product & Operations Leader** • +1 (555) 010-2040 • alex@example.com

## Core Competencies
Product Strategy • Roadmap Execution • Cross-Functional Leadership • P&L Ownership • Vendor Operations

## Leadership Experience
### Head of Product Operations — Horizon Group (2022 – Present)
- Directed quarterly delivery across 6 engineering and design squads
- Standardized sprint reviews and reduced launch cycle time by 35%

### Senior Product Manager — Northstar Inc. (2019 – 2022)
- Launched offline productivity suite adopted by 45,000+ monthly active professionals

## Education & Certifications
- **MBA, Business Strategy** — Metro Business School
- Certified Scrum Product Owner (CSPO)
            """.trimIndent()
        ),

        // EDUCATION
        OfflineDocTemplate(
            id = "edu_cornell_notes",
            title = "Cornell Lecture Notes",
            subtitle = "Cues, structured notes & key summary",
            category = TemplateCategory.EDUCATION,
            accentColorHex = 0xFF7C3AED,
            previewLines = listOf("COURSE: CS-301", "Topic: Operating Systems", "• Scheduling algorithms", "• Summary & exam cues"),
            starterDocumentTitle = "Lecture_Notes",
            starterMarkdown = """
# Lecture Notes — Course Name
**Date:** Today • **Instructor:** Prof. Name • **Topic:** Chapter 4 Core Concepts

## Key Questions & Cues
- What problem does this architecture solve?
- How do time and space complexity scale with input size?
- Which edge cases are tested on exams?

## Detailed Notes
### 1. Core Definitions
Write key principles, formulas, and theorems cleanly here.

### 2. Worked Examples
1. Step one: identify known variables and constraints.
2. Step two: apply the primary rule and simplify.
3. Step three: verify units and boundary conditions.

## 3-Line Summary
Summarize the entire lecture in three clear sentences for rapid pre-exam revision.
            """.trimIndent()
        ),
        OfflineDocTemplate(
            id = "edu_lab_report",
            title = "Science Lab Report",
            subtitle = "Hypothesis, apparatus, data table & conclusion",
            category = TemplateCategory.EDUCATION,
            accentColorHex = 0xFF059669,
            previewLines = listOf("LAB REPORT #04", "Objective & Hypothesis", "| Trial | Reading | Delta |", "Conclusion & Error Analysis"),
            starterDocumentTitle = "Lab_Report",
            starterMarkdown = """
# Laboratory Experiment Report
**Student:** Your Name • **Course:** Physics / Chemistry Lab • **Experiment #:** 04

## 1. Objective
Measure and verify the physical relationship under controlled laboratory conditions.

## 2. Apparatus & Materials
- Precision measuring gauge
- Calibration weights & timer
- Data recording sheet

## 3. Observations Table
| Trial | Input (x) | Measured (y) | Deviation |
| --- | --- | --- | --- |
| 1 | 10.0 | 19.8 | -0.2 |
| 2 | 20.0 | 40.1 | +0.1 |
| 3 | 30.0 | 59.9 | -0.1 |

## 4. Conclusion & Sources of Error
Experimental readings align closely with theoretical predictions within 1% tolerance.
            """.trimIndent()
        ),

        // BUSINESS
        OfflineDocTemplate(
            id = "biz_project_proposal",
            title = "Project Proposal",
            subtitle = "Executive brief, milestones & budget table",
            category = TemplateCategory.BUSINESS,
            accentColorHex = 0xFFD97706,
            previewLines = listOf("PROJECT PROPOSAL", "Executive Summary", "Timeline & Deliverables", "| Phase | Cost | Target |"),
            starterDocumentTitle = "Project_Proposal",
            starterMarkdown = """
# Project Proposal: Initiative Title
**Prepared For:** Client / Leadership Team • **Prepared By:** Your Name • **Status:** Draft

## Executive Summary
A concise overview of the business opportunity, proposed offline solution, and expected measurable impact within 90 days.

## Scope & Deliverables
1. **Phase 1 — Discovery & Architecture:** Requirements sign-off and technical blueprint
2. **Phase 2 — Core Implementation:** Production build, QA testing, and security audit
3. **Phase 3 — Rollout & Handover:** Documentation, training, and post-launch review

## Budget & Timeline
| Phase | Duration | Deliverable | Estimate |
| --- | --- | --- | --- |
| Phase 1 | 2 Weeks | Blueprint | $2,500 |
| Phase 2 | 4 Weeks | Release Build | $6,500 |
| Phase 3 | 1 Week | Handover | $1,000 |

## Next Steps
Approve Phase 1 milestones and confirm kickoff date.
            """.trimIndent()
        ),
        OfflineDocTemplate(
            id = "biz_meeting_minutes",
            title = "Meeting Minutes",
            subtitle = "Agenda, decisions & action owner checklist",
            category = TemplateCategory.BUSINESS,
            accentColorHex = 0xFFDC2626,
            previewLines = listOf("MEETING MINUTES", "Attendees & Agenda", "• Decisions Agreed", "- [ ] Action Item Owners"),
            starterDocumentTitle = "Meeting_Minutes",
            starterMarkdown = """
# Team Meeting Minutes
**Date:** Today • **Facilitator:** Name • **Attendees:** Team Members

## Agenda
1. Review previous sprint milestones
2. Discuss blockers and dependency handoffs
3. Confirm release readiness checklist

## Key Decisions
- Approved finalized release scope for upcoming milestone
- Agreed on weekly Wednesday checkpoint for QA verification

## Action Items
- [ ] Finalize design specs — Owner: Design Lead
- [ ] Complete regression suite — Owner: Engineering
- [ ] Publish release notes — Owner: Product Manager
            """.trimIndent()
        ),

        // LETTER
        OfflineDocTemplate(
            id = "let_cover_letter",
            title = "Job Cover Letter",
            subtitle = "Polished role-tailored application letter",
            category = TemplateCategory.LETTER,
            accentColorHex = 0xFF4F46E5,
            previewLines = listOf("Dear Hiring Manager,", "Re: Application for Role", "Key impact highlights", "Sincerely, Your Name"),
            starterDocumentTitle = "Cover_Letter",
            starterMarkdown = """
**Your Full Name**
City, State • email@example.com • +1 (555) 012-3456

**Hiring Manager**
Company Name

Dear Hiring Manager,

I am writing to express my strong interest in the **Role Title** position at **Company Name**. With hands-on experience shipping reliable, user-centered software, I am excited about the opportunity to contribute to your team's upcoming roadmap.

In my most recent role, I led the end-to-end delivery of core product workflows, improved runtime efficiency, and collaborated closely with designers and stakeholders to raise overall product quality.

Thank you for your time and consideration. I welcome the opportunity to discuss how my background aligns with your team's goals.

Sincerely,
**Your Full Name**
            """.trimIndent()
        ),
        OfflineDocTemplate(
            id = "let_formal_notice",
            title = "Formal Business Letter",
            subtitle = "Official request, leave, or confirmation letter",
            category = TemplateCategory.LETTER,
            accentColorHex = 0xFF0284C7,
            previewLines = listOf("OFFICIAL CORRESPONDENCE", "Subject: Formal Request", "Clear statement & dates", "Kind regards,"),
            starterDocumentTitle = "Formal_Letter",
            starterMarkdown = """
**Your Name / Department**
Organization Name
Date: Today

**Recipient Name**
Title, Organization

**Subject:** Formal Notice / Request

Dear Recipient Name,

I am writing to formally notify you regarding the matter detailed below and to request your confirmation at your earliest convenience.

- **Reference:** #2026-001
- **Effective Date:** Upcoming Date
- **Details:** Provide clear, factual context and any supporting attachments.

Please let me know if you require any additional documentation.

Kind regards,
**Your Full Name**
            """.trimIndent()
        )
    )

    fun byCategory(category: TemplateCategory): List<OfflineDocTemplate> =
        allTemplates.filter { it.category == category }
}
