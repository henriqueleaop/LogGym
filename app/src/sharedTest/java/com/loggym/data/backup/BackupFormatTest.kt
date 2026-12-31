package com.loggym.data.backup

import com.loggym.domain.model.WeekStart

import com.loggym.FAILED_REQUIREMENT
import com.loggym.assertRejects
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.backup.BackupMode
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class BackupFormatTest {
    private fun header(mode: BackupMode = BackupMode.FULL) = BackupHeader(mode = mode, createdAt = 1000,
        catalog = BackupFormat.catalog, floors = BackupFormat.tables.associateWith { 100L }, preferences = BackupPreferences("dark", false, restSoundEnabled = false))
    private fun encode(mode: BackupMode = BackupMode.FULL, rows: Sequence<BackupRow> = emptySequence()) = ByteArrayOutputStream().also { BackupFormat.write(it, header(mode), rows) }.toByteArray()
    private fun read(bytes: ByteArray) = BackupFormat.read(bytes.inputStream(), header = {}, row = {})
    @Test fun roundTripPreservesMetadataAndZeroNullAndUnicode() {
        val row = BackupRow("session_sets", buildJsonObject { put("weight_kg", 0.0); put("reps", 0); put("duration_seconds", JsonNull); put("name", "Execução 🏋") })
        var restored: BackupRow? = null
        val metadata = BackupFormat.read(encode(rows = sequenceOf(row)).inputStream(), header = {}, row = { restored = it })
        assertEquals(header(), metadata); assertEquals(row, restored)
    }
    @Test fun bothModalitiesRoundTrip() { BackupMode.entries.forEach { assertEquals(it, read(encode(it)).mode) } }
    @Test fun publicV1IsRejectedAndOnlyPrivateUndoCanUseLegacyPreferences() {
        val legacy = rewriteBackupHeader(encode(), ::s5Header)
        assertTrue(runCatching { read(legacy) }.exceptionOrNull() is IncompatibleBackupVersion)
        val undo = rewriteBackupHeader(legacy) { JsonObject(it + ("magic" to JsonPrimitive("LOGGYM_UNDO")) + ("previousOnboarding" to JsonPrimitive(true))) }
        val restored = BackupFormat.read(undo.inputStream(), internal = true, header = {}, row = {})
        assertFalse(restored.preferences.autoCompleteEnabled)
        assertRejects<IncompatibleBackupVersion> { read(undo) }
        val currentUndo = rewriteBackupHeader(encode()) { JsonObject(it + ("magic" to JsonPrimitive("LOGGYM_UNDO"))) }
        assertRejects<IllegalArgumentException>("Arquivo não é um backup LogGym") { read(currentUndo) }
    }
    @Test fun v2PersistsBothAutomaticPreferenceValuesAndRequiresTheField() {
        for (enabled in listOf(false, true)) {
            val bytes = rewriteBackupHeader(encode()) { h -> JsonObject(h + ("preferences" to
                JsonObject(h.getValue("preferences").jsonObject + ("autoCompleteEnabled" to JsonPrimitive(enabled))))) }
            assertEquals(BackupFormat.VERSION, read(bytes).version)
            assertEquals(enabled, read(bytes).preferences.autoCompleteEnabled)
        }
        val missing = rewriteBackupHeader(encode()) { h -> JsonObject(h + ("preferences" to
            JsonObject(h.getValue("preferences").jsonObject - "autoCompleteEnabled"))) }
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(missing) }
    }
    @Test fun rejectsUnknownVersionAndCatalog() {
        val bytes = encode()
        val newer = rewriteBackupHeader(bytes) { JsonObject(it + ("version" to JsonPrimitive(BackupFormat.VERSION + 1))) }
        assertRejects<IncompatibleBackupVersion> { read(newer) }
        val unknown = rewriteBackupHeader(bytes) { JsonObject(it + ("catalog" to JsonPrimitive("unknown"))) }
        assertRejects<IllegalArgumentException>("Catálogo de exercícios mais novo") { read(unknown) }
    }
    /** S16: o hash do catálogo original (v1) é imutável, e arquivos com ele continuam aceitos. */
    @Test fun catalogIsVersionedAndLegacyHashStaysStable() {
        assertEquals("adf8dd2672b6058798d707591396832b9de88ee5e81869620f49797921bc694a", BackupFormat.catalogHash(1))
        // Calculado à parte, a partir do código publicado na 0.6.1.
        assertEquals("24b8fcb876d54abf664295543fd920f5f31a32962531188dd7ded397cae6c7aa", BackupFormat.catalogHash(2))
        // Calculado à parte, a partir do catálogo publicado na 0.8.0 (antes de "duas polias").
        assertEquals("57c3e014a51bf24e485cdc6116ed80e78544cdf1634bb0a7b82146731fa041f7", BackupFormat.catalogHash(3))
        // Calculado à parte, a partir do código publicado na 0.8.1: os fatores da S21 não podem entrar no hash.
        assertEquals("8ff5e1283db18b9d4e59ff0529322eee3ec0444ca9ee4dafa1e36f1e7296b61e", BackupFormat.catalogHash(4))
        // Do cabeçalho de um backup v13 exportado pelo app antes dos exercícios pai.
        assertEquals("cc7c7902741dbf45999ae114acf1561e3e37add8a8252adfc3ba03788902b2d1", BackupFormat.catalogHash(5))
        // Do cabeçalho de um backup v14 exportado pelo app antes dos subgrupos novos.
        assertEquals("c5ff9da0abbb2bd8b9866b1d9146e1e3b2f012f2945c476c951856890a67bcfd", BackupFormat.catalogHash(6))
        // Calculado à parte, a partir das planilhas do catálogo v7, antes de reunir os abdominais.
        assertEquals("fb2b66d7475714292ff68156acaf79aaabd07a4f751599b0e333d1dee7415a00", BackupFormat.catalogHash(7))
        // Calculado à parte, com o código publicado na 1.0.0, antes de separar as características.
        assertEquals("6a5829227423474aed9aa2e13c884f3599ceb0966d39a2f15a666f9f0b4b0a38", BackupFormat.catalogHash(8))
        // Calculado à parte, com o código da 1.1.0 antes da revisão da participação muscular.
        assertEquals("b5dd01b1d67c10deccc45a883825442706714bc9a338f4cfeacc7e5cfbb6cb01", BackupFormat.catalogHash(9))
        // Do cabeçalho de um backup do catálogo v10, instalado em aparelho antes da segunda revisão.
        assertEquals("7d55e600f79cfde3c27ddb0c98db18daaa1fc2d0d15c352716d5dc0518e3a0bd", BackupFormat.catalogHash(10))
        // Calculado à parte, com o código publicado na 1.1.0, antes de separar braquial, braquiorradial, tibial e manguito.
        assertEquals("3d59ee3612dacc6378f3db26e3461e5e48e3849042808392d36b1f2208fd80fa", BackupFormat.catalogHash(11))
        assertEquals((1..12).toList(), (1..12).map { BackupFormat.catalogVersionOf(BackupFormat.catalogHash(it)) })
        assertEquals(com.loggym.data.seed.NativeExercises.CATALOG_VERSION, BackupFormat.catalogVersionOf(BackupFormat.catalog))
        val legacy = encode().toString(Charsets.UTF_8).replace(BackupFormat.catalog, BackupFormat.catalogHash(1))
        assertEquals(BackupFormat.catalogHash(1), read(rewriteBackupHeader(legacy.toByteArray()) { it }).catalog)
    }
    /** S15: arquivos v2 continuam importáveis; as linhas carregam a versão de origem para receber defaults. */
    @Test fun v2RemainsReadableAndRowsCarryTheirSourceVersion() {
        val row = BackupRow("plans", buildJsonObject { put("id", 1) })
        val v2 = rewriteBackupHeader(encode(rows = sequenceOf(row))) { JsonObject(it + ("version" to JsonPrimitive(2))) }
        var restored: BackupRow? = null
        assertEquals(2, BackupFormat.read(v2.inputStream(), header = {}, row = { restored = it }).version)
        assertEquals(2, restored!!.version)
        assertEquals(BackupFormat.VERSION, header().version)
    }
    @Test fun requiresFooterAndChecksumAndNoTrailingData() {
        val bytes = encode(); val text = bytes.toString(Charsets.UTF_8)
        read(bytes)
        assertRejects<IllegalArgumentException>("Registro truncado") { read(bytes.copyOf(bytes.size - 2)) }
        assertRejects<IllegalArgumentException>("Backup incompleto") { read(text.substringBeforeLast("{\"recordType\":\"end\"").toByteArray()) }
        assertRejects<IllegalArgumentException>("Dados após o rodapé") { read(bytes + "{}\n".toByteArray()) }
        val tampered = text.replace("\"createdAt\":1000", "\"createdAt\":2000")
        assertNotEquals(text, tampered)
        assertRejects<IllegalArgumentException>("Integridade inválida") { read(tampered.toByteArray()) }
        val miscounted = text.replace("\"plans\":0", "\"plans\":1")
        assertNotEquals(text, miscounted)
        assertRejects<IllegalArgumentException>("Contagens inválidas") { read(miscounted.toByteArray()) }
    }
    @Test fun rejectsDuplicateKeysMissingFieldsAndWrongTypes() {
        val bytes = encode(); val version = "\"version\":${BackupFormat.VERSION}"
        assertEquals(BackupPreferences("light", false, restSoundEnabled = false), read(editBackupText(bytes, "\"theme\":\"dark\"", "\"theme\":\"light\"")).preferences)
        assertRejects<IllegalArgumentException>("Propriedade duplicada") { read(editBackupText(bytes, version, "$version,$version")) }
        listOf("\"magic\":\"LOGGYM_BACKUP\"," to "",
            "\"prefillEnabled\":false" to "\"prefillEnabled\":\"false\"",
            ",\"autoCompleteEnabled\":false" to "",
            "\"autoCompleteEnabled\":false" to "\"autoCompleteEnabled\":\"false\"",
            ",\"restSoundEnabled\":false" to "",
            "\"theme\":\"dark\"" to "\"theme\":\"pink\"",
            "\"floors\":{" to "\"unknown\":1,\"floors\":{").forEach { (old, new) ->
            assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(editBackupText(bytes, old, new)) }
        }
    }
    /** S19: o som do descanso é obrigatório e booleano a partir da v8, e não pode aparecer em arquivo anterior. */
    @Test fun v8RequiresRestSoundAndOlderVersionsStayWithoutIt() {
        val bytes = encode()
        assertEquals(false, read(bytes).preferences.restSoundEnabled)
        listOf("\"false\"", "null").forEach { value ->
            assertRejects<IllegalArgumentException>("Preferência de som inválida") {
                read(editBackupText(bytes, "\"restSoundEnabled\":false", "\"restSoundEnabled\":$value"))
            }
        }
        val v7 = rewriteBackupHeader(bytes) { JsonObject(it + ("version" to JsonPrimitive(7))) }
        assertNull(read(v7).preferences.restSoundEnabled)
        val version = "\"version\":${BackupFormat.VERSION}"
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(editBackupText(bytes, version, "\"version\":7")) }
        assertRejects<IllegalArgumentException>("Preferência de som ausente") {
            BackupFormat.write(ByteArrayOutputStream(), header().copy(preferences = BackupPreferences("dark", false)), emptySequence())
        }
    }
    @Test fun rejectsOversizedRecordAndMalformedUtf8() {
        val huge = sequenceOf(BackupRow("exercises", buildJsonObject { put("description", "x".repeat(BackupFormat.MAX_LINE)) }))
        assertRejects<IllegalArgumentException>("Limite de tamanho do backup excedido") { encode(rows = huge) }
        assertRejects<IllegalArgumentException>("Limite de tamanho excedido") { read(ByteArray(BackupFormat.MAX_LINE + 1) { 'x'.code.toByte() }) }
        assertRejects<java.nio.charset.CharacterCodingException> { read(byteArrayOf(0xc3.toByte(), 0x28, 10)) }
    }
    /** S21: até a v9 são sete tabelas; a dos grupos personalizados não pode faltar na v10 nem aparecer antes dela. */
    @Test fun customGroupsBelongToTheCatalogAndOnlyExistFromV10() {
        val group = BackupRow("custom_muscle_groups", buildJsonObject { put("id", 1) })
        read(encode(BackupMode.WITHOUT_HISTORY, sequenceOf(group)))
        val text = "\"version\":${BackupFormat.VERSION}"
        val old = rewriteBackupHeader(encode()) { JsonObject(it + ("version" to JsonPrimitive(9))) }
        assertEquals(BackupFormat.tables.toSet() - "custom_muscle_groups" - "session_planned_exercises" - "plan_versions" - "plan_version_exercises" - "custom_exercise_bases" - "exercise_base_notes", read(old).floors.keys)
        // Cabeçalho da v10 rotulado como v9, e o contrário.
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(editBackupText(encode(), text, "\"version\":9")) }
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(editBackupText(old, "\"version\":9", text)) }
    }
    @Test fun rejectsSessionsInWithoutHistoryAndUnorderedTables() {
        val session = BackupRow("sessions", buildJsonObject {})
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { encode(BackupMode.WITHOUT_HISTORY, sequenceOf(session)) }
        val mislabeled = editBackupText(encode(rows = sequenceOf(session)), "\"mode\":\"FULL\"", "\"mode\":\"WITHOUT_HISTORY\"")
        assertRejects<IllegalArgumentException>("Backup sem histórico contém sessões") { read(mislabeled) }
        assertRejects<IllegalArgumentException>("Registros fora de ordem") {
            encode(rows = sequenceOf(BackupRow("plans", buildJsonObject {}), BackupRow("exercises", buildJsonObject {})))
        }
    }

    /** UX-FB-31: a v11 leva o dia de início; ausente ou nulo não recusa o arquivo e vira segunda ao restaurar. */
    @Test fun v11CarriesWeekStartAndToleratesItsAbsence() {
        val bytes = ByteArrayOutputStream().also { BackupFormat.write(it, header().copy(preferences =
            BackupPreferences("dark", false, restSoundEnabled = false, weekStart = "sunday")), emptySequence()) }.toByteArray()
        val field = "\"weekStart\":\"sunday\""
        assertEquals("sunday", read(bytes).preferences.weekStart)
        for (edited in listOf(editBackupText(bytes, ",$field", ""), editBackupText(bytes, field, "\"weekStart\":null")))
            assertEquals(WeekStart.MONDAY, WeekStart.fromKey(read(edited).preferences.weekStart))
        for (value in listOf("\"feriado\"", "1", "true", "\"\"")) assertRejects<IllegalArgumentException>("Início da semana inválido") {
            read(editBackupText(bytes, field, "\"weekStart\":$value"))
        }
        val v10 = rewriteBackupHeader(bytes) { JsonObject(it + ("version" to JsonPrimitive(10))) }
        assertEquals(WeekStart.MONDAY, WeekStart.fromKey(read(v10).preferences.weekStart))
        // Um arquivo v10 com o campo novo não é um v10 válido.
        val version = "\"version\":${BackupFormat.VERSION}"
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(editBackupText(bytes, version, "\"version\":10")) }
    }

    /** UX-FB-37: os quatro dias novos só existem a partir da v13. */
    @Test fun v13AcceptsEveryWeekStartAndOlderVersionsOnlyThree() {
        fun file(day: String) = ByteArrayOutputStream().also { BackupFormat.write(it, header().copy(preferences =
            BackupPreferences("dark", false, restSoundEnabled = false, weekStart = day)), emptySequence()) }.toByteArray()
        for (start in WeekStart.entries) {
            assertEquals(start.key, read(file(start.key)).preferences.weekStart)
            for (version in 11..12) {
                val old = rewriteBackupHeader(file(start.key)) { JsonObject(it + ("version" to JsonPrimitive(version))) }
                if (start in setOf(WeekStart.SUNDAY, WeekStart.MONDAY, WeekStart.SATURDAY)) assertEquals(start.key, read(old).preferences.weekStart)
                else assertRejects<IllegalArgumentException>("Início da semana inválido") { read(old) }
            }
        }
    }

    /** UX-FB-40: as versões são histórico; não faltam na v13, não aparecem antes dela nem em um backup sem histórico. */
    @Test fun planVersionsAreHistoryAndOnlyExistFromV13() {
        val rows = sequenceOf(BackupRow("plan_versions", buildJsonObject { put("id", 1) }))
        read(encode(rows = rows))
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { encode(BackupMode.WITHOUT_HISTORY, rows) }
        val old = rewriteBackupHeader(encode()) { JsonObject(it + ("version" to JsonPrimitive(12))) }
        assertEquals(BackupFormat.tables.toSet() - "plan_versions" - "plan_version_exercises" - "custom_exercise_bases" - "exercise_base_notes", read(old).floors.keys)
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(editBackupText(encode(), "\"version\":${BackupFormat.VERSION}", "\"version\":12")) }
    }

    /** UX-FB-42: a observação do exercício pai é do cadastro: vai também no backup sem histórico, e só existe desde a v15. */
    @Test fun baseNotesBelongToTheCatalogAndOnlyExistFromV15() {
        val rows = sequenceOf(BackupRow("exercise_base_notes", buildJsonObject { put("id", 1) }))
        read(encode(BackupMode.WITHOUT_HISTORY, rows))
        val old = rewriteBackupHeader(encode()) { JsonObject(it + ("version" to JsonPrimitive(14))) }
        assertEquals(BackupFormat.tables.toSet() - "exercise_base_notes", read(old).floors.keys)
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { read(editBackupText(encode(), "\"version\":${BackupFormat.VERSION}", "\"version\":14")) }
    }

    /** UX-FB-41: a ordem dos treinos entra na v13; ausente ou nula vale a do plano, e um arquivo v12 não a tem. */
    @Test fun v13CarriesWorkoutOrderAndToleratesItsAbsence() {
        val bytes = ByteArrayOutputStream().also { BackupFormat.write(it, header().copy(preferences =
            BackupPreferences("dark", false, restSoundEnabled = false, workoutOrder = "done_last")), emptySequence()) }.toByteArray()
        val field = "\"workoutOrder\":\"done_last\""
        fun order(file: ByteArray) = com.loggym.domain.model.WorkoutOrder.fromKey(read(file).preferences.workoutOrder)
        assertEquals(com.loggym.domain.model.WorkoutOrder.DONE_LAST, order(bytes))
        for (edited in listOf(editBackupText(bytes, ",$field", ""), editBackupText(bytes, field, "\"workoutOrder\":null"),
            rewriteBackupHeader(bytes) { JsonObject(it + ("version" to JsonPrimitive(12))) })) assertEquals(com.loggym.domain.model.WorkoutOrder.PLAN, order(edited))
        for (value in listOf("\"outra\"", "1", "\"\"")) assertRejects<IllegalArgumentException>("Ordem dos treinos inválida") {
            read(editBackupText(bytes, field, "\"workoutOrder\":$value"))
        }
    }

    /** UX-FB-60: a classificação das estatísticas entra na v17; ausente ou nula vale a de hoje, e um arquivo v16 não a tem. */
    @Test fun v17CarriesMuscleClassificationAndToleratesItsAbsence() {
        val bytes = ByteArrayOutputStream().also { BackupFormat.write(it, header().copy(preferences =
            BackupPreferences("dark", false, restSoundEnabled = false, muscleClassification = "recorded")), emptySequence()) }.toByteArray()
        val field = "\"muscleClassification\":\"recorded\""
        fun mode(file: ByteArray) = com.loggym.domain.model.MuscleClassification.fromKey(read(file).preferences.muscleClassification)
        assertEquals(com.loggym.domain.model.MuscleClassification.RECORDED, mode(bytes))
        for (edited in listOf(editBackupText(bytes, ",$field", ""), editBackupText(bytes, field, "\"muscleClassification\":null"),
            rewriteBackupHeader(bytes) { JsonObject(it + ("version" to JsonPrimitive(16))) })) assertEquals(com.loggym.domain.model.MuscleClassification.CURRENT, mode(edited))
        for (value in listOf("\"outra\"", "1", "\"\"")) assertRejects<IllegalArgumentException>("Classificação muscular inválida") {
            read(editBackupText(bytes, field, "\"muscleClassification\":$value")) }
    }

    /** UX-FB-62: repetir no outro lado também entra na v17; ausente ou nula vale ligada, e um arquivo v16 não a tem. */
    @Test fun v17CarriesMirrorSidesAndToleratesItsAbsence() {
        val bytes = ByteArrayOutputStream().also { BackupFormat.write(it, header().copy(preferences =
            BackupPreferences("dark", false, restSoundEnabled = false, mirrorSidesEnabled = false)), emptySequence()) }.toByteArray()
        val field = "\"mirrorSidesEnabled\":false"
        assertEquals(false, read(bytes).preferences.mirrorSidesEnabled)
        for (edited in listOf(editBackupText(bytes, ",$field", ""), editBackupText(bytes, field, "\"mirrorSidesEnabled\":null"),
            rewriteBackupHeader(bytes) { JsonObject(it + ("version" to JsonPrimitive(16))) })) assertTrue(read(edited).preferences.mirrorSidesEnabled ?: true)
        for (value in listOf("\"false\"", "1", "\"\"")) assertRejects<IllegalArgumentException>("Preenchimento do outro lado inválido") {
            read(editBackupText(bytes, field, "\"mirrorSidesEnabled\":$value")) }
    }
}
