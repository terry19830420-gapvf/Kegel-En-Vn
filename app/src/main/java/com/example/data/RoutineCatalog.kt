package com.example.data

object RoutineCatalog {
    val routines: List<KegelRoutine> = listOf(
        KegelRoutine(
            id = "gentle_awakening",
            titleEn = "Gentle Awakening",
            titleVi = "Đánh thức dịu dàng",
            subtitleEn = "3s lift · 1s pause · 4s release",
            subtitleVi = "3s nâng · 1s giữ · 4s thả lỏng",
            benefitEn = "Ideal starting rhythm to sense your pelvic floor without tension.",
            benefitVi = "Nhịp khởi đầu lý tưởng để cảm nhận cơ sàn chậu nhẹ nhàng, không căng cứng.",
            levelEn = "Beginner",
            levelVi = "Mới bắt đầu",
            squeezeSeconds = 3,
            holdSeconds = 1,
            relaxSeconds = 4,
            reps = 8,
            sets = 1,
            accentRole = RoutineAccent.TERRACOTTA
        ),
        KegelRoutine(
            id = "core_harmony",
            titleEn = "Core Harmony",
            titleVi = "Cân bằng vùng lõi",
            subtitleEn = "4s lift · 4s hold · 5s release",
            subtitleVi = "4s nâng · 4s giữ · 5s thả lỏng",
            benefitEn = "Daily endurance flow supporting bladder confidence and posture.",
            benefitVi = "Bài tập bền sức mỗi ngày, hỗ trợ kiểm soát bàng quang và dáng đứng.",
            levelEn = "Daily Flow",
            levelVi = "Hàng ngày",
            squeezeSeconds = 4,
            holdSeconds = 4,
            relaxSeconds = 5,
            reps = 10,
            sets = 1,
            accentRole = RoutineAccent.HONEY
        ),
        KegelRoutine(
            id = "quick_pulse",
            titleEn = "Quick Pulse",
            titleVi = "Nhịp nhanh săn chắc",
            subtitleEn = "2s lift · 0s hold · 2s release",
            subtitleVi = "2s nâng · 0s giữ · 2s thả lỏng",
            benefitEn = "Fast-twitch response for sneezing, laughing, and active movement.",
            benefitVi = "Phản xạ nhanh khi hắt hơi, cười lớn hoặc vận động mạnh.",
            levelEn = "Responsive",
            levelVi = "Phản xạ",
            squeezeSeconds = 2,
            holdSeconds = 0,
            relaxSeconds = 2,
            reps = 12,
            sets = 1,
            accentRole = RoutineAccent.ROSE_CLAY
        ),
        KegelRoutine(
            id = "evening_release",
            titleEn = "Evening Release",
            titleVi = "Thư giãn buổi tối",
            subtitleEn = "2s soft lift · 1s hold · 6s deep relax",
            subtitleVi = "2s nâng nhẹ · 1s giữ · 6s thả sâu",
            benefitEn = "Long exhale release to soften tight pelvic muscles and ease into rest.",
            benefitVi = "Thở ra sâu giúp thả lỏng cơ sàn chậu căng mỏi và ngủ ngon hơn.",
            levelEn = "Restorative",
            levelVi = "Phục hồi",
            squeezeSeconds = 2,
            holdSeconds = 1,
            relaxSeconds = 6,
            reps = 8,
            sets = 1,
            accentRole = RoutineAccent.SAGE
        )
    )

    fun byId(id: String): KegelRoutine =
        routines.firstOrNull { it.id == id } ?: routines.first()
}
