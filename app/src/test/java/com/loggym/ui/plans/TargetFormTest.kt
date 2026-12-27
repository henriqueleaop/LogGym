package com.loggym.ui.plans

import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.TrackingType
import com.loggym.ui.util.formatRest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class TargetFormTest {

    @Test
    fun `formulario novo comeca vazio e e invalido - RF-143`() {
        assertEquals(TargetFormResult.Invalid(TargetFormError.MISSING_SETS), TargetForm().validate())
    }

    @Test
    fun `padrao so e aplicado quando pedido - RF-143`() {
        val result = TargetForm().withDefault().validate()

        assertEquals(TargetFormResult.Valid(InputRules.DEFAULT_TARGET), result)
    }

    @Test
    fun `valida series, repeticoes e faixa - RF-50 a RF-53`() {
        assertEquals(invalid(TargetFormError.INVALID_SETS), TargetForm("0", "8", "12").validate())
        assertEquals(invalid(TargetFormError.MISSING_REPS), TargetForm("3", "", "").validate())
        assertEquals(invalid(TargetFormError.INVALID_REPS), TargetForm("3", "-1", "12").validate())
        assertEquals(invalid(TargetFormError.MIN_GREATER_THAN_MAX), TargetForm("3", "12", "8").validate())
    }

    @Test
    fun `aceita valores altos sem teto - RF-141`() {
        val result = TargetForm("10", "50", "100", restSeconds = "600").validate()

        assertEquals(TargetFormResult.Valid(ExerciseTarget.Repetitions(10, 50, 100, Duration.ofSeconds(600))), result)
    }

    @Test
    fun `descanso anda em passos de 15 s entre 0 e 600 - RF-142`() {
        assertEquals("15", TargetForm().adjustRest(+1).restSeconds)
        assertEquals("0", TargetForm().adjustRest(-1).restSeconds)
        assertEquals("600", TargetForm(restSeconds = "590").adjustRest(+1).restSeconds)
        assertEquals("52", TargetForm(restSeconds = "37").adjustRest(+1).restSeconds)
        assertEquals("22", TargetForm(restSeconds = "37").adjustRest(-1).restSeconds)
    }

    @Test fun `descanso invalido nao e transformado nem salvo`() {
        for (text in listOf("-1", "601", "3.7", "3,7", "abc", "999999999999999999999999")) {
            val form = TargetForm("3", "8", "12", restSeconds = text)
            assertEquals(invalid(TargetFormError.INVALID_REST), form.validate())
            assertEquals(form, form.adjustRest(1))
        }
        assertEquals(0L, (TargetForm("3", "8", "12").validate() as TargetFormResult.Valid).target.rest.seconds)
    }

    @Test
    fun `entradas nao numericas sao rejeitadas pela validacao explicita`() {
        for (text in listOf("1a", "2-3", "3,5", "1.5", " 4 ")) {
            assertEquals(invalid(TargetFormError.INVALID_SETS), TargetForm(sets = text, repMin = "8", repMax = "12").validate())
            assertEquals(invalid(TargetFormError.INVALID_REPS), TargetForm(sets = "3", repMin = text, repMax = "12").validate())
            assertEquals(invalid(TargetFormError.INVALID_REPS), TargetForm(sets = "3", repMin = "8", repMax = text).validate())
            assertEquals(
                invalid(TargetFormError.INVALID_REPS),
                TargetForm(sets = "3", repetitionMode = RepetitionMode.FIXED, fixedReps = text).validate(),
            )
            assertEquals(
                invalid(TargetFormError.INVALID_DURATION),
                TargetForm(sets = "3", trackingType = TrackingType.TIME, durationSeconds = text).validate(),
            )
            assertEquals(invalid(TargetFormError.INVALID_REST), TargetForm("3", "8", "12", restSeconds = text).validate())
        }
    }

    @Test
    fun `descanso e exibido em minutos e segundos`() {
        assertEquals("0:00", formatRest(0))
        assertEquals("1:30", formatRest(90))
        assertEquals("10:00", formatRest(600))
    }

    private fun invalid(error: TargetFormError) = TargetFormResult.Invalid(error)

    @Test fun `minimo vazio normaliza para zero e maximo e obrigatorio`() {
        assertEquals(0, (TargetForm("3", "", "12").validate() as TargetFormResult.Valid).target.repMin)
        assertEquals(invalid(TargetFormError.INVALID_REPS), TargetForm("3", "0", "0").validate())
    }

    @Test fun `fixo valida valor positivo e reabre sem migracao`() {
        val form = TargetForm(sets = "3", repetitionMode = RepetitionMode.FIXED, fixedReps = "10")
        val target = (form.validate() as TargetFormResult.Valid).target
        assertEquals(10, target.repMin)
        assertEquals(10, target.repMax)
        assertEquals(RepetitionMode.FIXED, TargetForm.from(target).repetitionMode)
        for (value in listOf("", "0", "-1", "1.5")) {
            org.junit.Assert.assertTrue(form.copy(fixedReps = value).validate() is TargetFormResult.Invalid)
        }
        val range = form.copy(repetitionMode = RepetitionMode.RANGE, repMin = "8", repMax = "12")
        assertEquals("10", range.copy(repetitionMode = RepetitionMode.FIXED).fixedReps)
    }

    @Test fun `descanso entre lados vazio equivale a zero e so vale para unilateral - UX-FB-15`() {
        val form = TargetForm("3", "8", "12", restSeconds = "90", unilateral = true)
        fun side(value: String, base: TargetForm = form) = (base.copy(sideRestSeconds = value).validate() as TargetFormResult.Valid).target.sideRestSeconds
        assertEquals(0, side(""))
        assertEquals(0, side("0"))
        assertEquals(600, side("600"))
        assertEquals(null, side("30", form.copy(unilateral = false)))
        for (value in listOf("601", "-1", "x", "1.5", "1,5", "99999999999")) assertEquals(invalid(TargetFormError.INVALID_SIDE_REST), form.copy(sideRestSeconds = value).validate())
        val target = (form.copy(sideRestSeconds = "20").validate() as TargetFormResult.Valid).target
        assertEquals("20", TargetForm.from(target, unilateral = true).withDefault().sideRestSeconds)
    }

    @Test fun `serie de tempo mostra a troca de 5 s ja praticada e aceita retira-la - S18`() {
        val old = ExerciseTarget.Timed(3, 30, Duration.ofSeconds(60))
        val form = TargetForm.from(old, unilateral = true)
        assertEquals("5", form.sideRestSeconds)
        assertEquals("", TargetForm.from(old, unilateral = false).sideRestSeconds)
        assertEquals(0, (form.copy(sideRestSeconds = "").validate() as TargetFormResult.Valid).target.sideRestSeconds)
        assertEquals("0", TargetForm.from(old.copy(sideRestSeconds = 0), unilateral = true).sideRestSeconds)
    }

    @Test
    fun `toques nunca invertem a faixa nem deixam repeticoes sem valor - UX-FB-43`() {
        val form = TargetForm("3", "8", "9")
        assertEquals("10" to "10", form.adjustRepMin(+2).let { it.repMin to it.repMax })
        assertEquals("6" to "6", form.adjustRepMax(-3).let { it.repMin to it.repMax })
        assertEquals("0" to "1", TargetForm("3", "0", "1").adjustRepMin(-1).adjustRepMax(-1).let { it.repMin to it.repMax })
        val fixed = TargetForm("3", "8", "12").withMode(RepetitionMode.FIXED)
        assertEquals("10", fixed.fixedReps)
        assertEquals("8" to "12", fixed.withMode(RepetitionMode.RANGE).let { it.repMin to it.repMax })
        val range = TargetForm("3", repetitionMode = RepetitionMode.FIXED, fixedReps = "5").withMode(RepetitionMode.RANGE)
        assertEquals("8" to "12", range.repMin to range.repMax)
    }
}
