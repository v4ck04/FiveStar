package com.fivestar.app.data.model

/** Mala biblioteka vežbi i obroka koja treneru ubrzava pravljenje planova. */
object ExerciseLibrary {
    val byGroup: Map<MuscleGroup, List<String>> = mapOf(
        MuscleGroup.CHEST to listOf("Bench press", "Kosi bench bučicama", "Sklekovi", "Razvlačenje na kablovima"),
        MuscleGroup.BACK to listOf("Zgibovi", "Veslanje šipkom", "Lat pulldown", "Mrtvo dizanje"),
        MuscleGroup.SHOULDERS to listOf("Vojnički potisak", "Odručenje bučicama", "Face pull", "Arnold press"),
        MuscleGroup.BICEPS to listOf("Pregib šipkom", "Hammer pregib", "Pregib na Scott klupi"),
        MuscleGroup.TRICEPS to listOf("Propadanja", "Francuski potisak", "Ekstenzija na kablu"),
        MuscleGroup.LEGS to listOf("Čučanj", "Nožna presa", "Iskorak", "Rumunsko mrtvo dizanje", "Ekstenzija nogu"),
        MuscleGroup.GLUTES to listOf("Hip thrust", "Glute bridge", "Bugarski čučanj"),
        MuscleGroup.CALVES to listOf("Podizanje na prste stojeći", "Podizanje na prste sedeći"),
        MuscleGroup.ABS to listOf("Plank", "Trbušnjaci", "Podizanje nogu u visu", "Ruski twist"),
        MuscleGroup.NECK to listOf("Izometrija vrata", "Sleganje ramenima (shrug)"),
        MuscleGroup.CARDIO to listOf("Traka – intervali", "Bicikl", "Veslački ergometar", "Preskakanje vijače", "Burpees"),
    )
}

data class MealTemplate(val name: String, val description: String, val p: Double, val c: Double, val f: Double)

object MealLibrary {
    /** Udeo kalorija iz proteina/UH/masti (p+c+f = 1). */
    val byType: Map<MealType, List<MealTemplate>> = mapOf(
        MealType.BREAKFAST to listOf(
            MealTemplate("Ovsena kaša sa voćem", "Ovsene pahuljice, mleko, banana, borovnice, med", 0.18, 0.62, 0.20),
            MealTemplate("Omlet sa povrćem", "Jaja, paprika, spanać, integralni hleb", 0.30, 0.35, 0.35),
            MealTemplate("Grčki jogurt i granola", "Grčki jogurt, granola, orasi", 0.28, 0.45, 0.27),
        ),
        MealType.LUNCH to listOf(
            MealTemplate("Piletina sa pirinčem", "Pileći file, basmati pirinač, brokoli", 0.35, 0.45, 0.20),
            MealTemplate("Ćuretina i batat", "Ćureće meso, pečeni batat, salata", 0.33, 0.47, 0.20),
            MealTemplate("Junetina sa kinoom", "Junetina, kinoa, grilovano povrće", 0.32, 0.38, 0.30),
        ),
        MealType.SNACK to listOf(
            MealTemplate("Proteinski šejk", "Whey protein, banana, mleko", 0.40, 0.45, 0.15),
            MealTemplate("Jabuka i puter od kikirikija", "Jabuka, 1 kašika putera od kikirikija", 0.12, 0.50, 0.38),
            MealTemplate("Skyr i bademi", "Skyr jogurt, šaka badema", 0.35, 0.25, 0.40),
        ),
        MealType.DINNER to listOf(
            MealTemplate("Losos sa povrćem", "Losos, grilovane tikvice, krompir", 0.32, 0.30, 0.38),
            MealTemplate("Tunjevina salata", "Tunjevina, mix salata, maslinovo ulje, integralni hleb", 0.38, 0.30, 0.32),
            MealTemplate("Piletina sa tortiljom", "Piletina, integralna tortilja, povrće, jogurt sos", 0.35, 0.40, 0.25),
        ),
    )

    /** Pravi obrok od šablona tako da ima tačno [kcal] kalorija. */
    fun build(type: MealType, t: MealTemplate, kcal: Int) = Meal(
        type = type.name,
        name = t.name,
        description = t.description,
        time = type.defaultTime,
        calories = kcal,
        protein = (kcal * t.p / 4).toInt(),
        carbs = (kcal * t.c / 4).toInt(),
        fat = (kcal * t.f / 9).toInt(),
    )
}
