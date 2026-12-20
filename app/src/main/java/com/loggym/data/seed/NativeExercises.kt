package com.loggym.data.seed

import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Equipment.BARBELL
import com.loggym.domain.model.Equipment.CABLE
import com.loggym.domain.model.Equipment.DUMBBELL
import com.loggym.domain.model.Equipment.DUMBBELLS
import com.loggym.domain.model.Equipment.MACHINE
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.MuscleGroup.ABDUCTORS
import com.loggym.domain.model.MuscleGroup.ABS
import com.loggym.domain.model.MuscleGroup.ADDUCTORS
import com.loggym.domain.model.MuscleGroup.BACK
import com.loggym.domain.model.MuscleGroup.BICEPS
import com.loggym.domain.model.MuscleGroup.CALVES
import com.loggym.domain.model.MuscleGroup.CHEST
import com.loggym.domain.model.MuscleGroup.FOREARMS
import com.loggym.domain.model.MuscleGroup.GLUTES
import com.loggym.domain.model.MuscleGroup.HAMSTRINGS
import com.loggym.domain.model.MuscleGroup.QUADS
import com.loggym.domain.model.MuscleGroup.SHOULDERS
import com.loggym.domain.model.MuscleGroup.TRAPS
import com.loggym.domain.model.MuscleGroup.TRICEPS

data class NativeExercise(
    val key: String,
    val name: String,
    val muscleGroups: Set<MuscleGroup>,
    val description: String,
    val trackingType: TrackingType = TrackingType.WEIGHT_REPS,
    /** S16: um lado por vez. */
    val isUnilateral: Boolean = false,
    /** S16: versão do catálogo em que o exercício entrou (1 = catálogo original). Nunca muda após publicada. */
    val catalogVersion: Int = 1,
    val equipment: Equipment? = null,
    val isAlternating: Boolean = false,
) {
    /** Os grupos são declarados em ordem de relevância. */
    val primaryGroup: MuscleGroup get() = muscleGroups.first()
}

/**
 * Biblioteca nativa (decisão S1-04, ampliada para cerca de 200 exercícios na S17).
 * Nome no padrão "Movimento + variação + equipamento"; grupos em ordem de relevância.
 * As chaves são estáveis e referenciadas pelos templates. Uma chave publicada nunca muda (RF-148).
 */
object NativeExercises {

    /** S16: versão vigente do catálogo; um backup de catálogo mais novo pede atualização do app. */
    const val CATALOG_VERSION = 3

    private fun ex(key: String, name: String, vararg groups: MuscleGroup, description: String,
        tracking: TrackingType = TrackingType.WEIGHT_REPS, unilateral: Boolean = false, since: Int = 1,
        equipment: Equipment? = null, alternating: Boolean = false) =
        NativeExercise(key, name, groups.toSet(), description, tracking, unilateral, since, equipment, alternating)

    val all: List<NativeExercise> = listOf(
        // Peito
        ex("supino_reto", "Supino reto com barra", CHEST, TRICEPS, SHOULDERS,
            equipment = BARBELL, description = "Deitado no banco reto, desça a barra até o meio do peito e empurre até estender os cotovelos."),
        ex("supino_reto_halteres", "Supino reto com halteres", CHEST, TRICEPS, SHOULDERS,
            equipment = DUMBBELLS, description = "Deitado no banco reto, desça os halteres ao lado do peito e empurre aproximando-os no alto."),
        ex("supino_inclinado_barra", "Supino inclinado com barra", CHEST, SHOULDERS, TRICEPS,
            equipment = BARBELL, description = "No banco inclinado a 30–45°, desça a barra até a parte alta do peito e empurre."),
        ex("supino_inclinado_halteres", "Supino inclinado com halteres", CHEST, SHOULDERS, TRICEPS,
            equipment = DUMBBELLS, description = "No banco inclinado a 30–45°, desça os halteres ao lado do peito e empurre para cima."),
        ex("supino_declinado", "Supino declinado com barra", CHEST, TRICEPS,
            equipment = BARBELL, description = "No banco declinado, desça a barra até a parte baixa do peito e empurre."),
        ex("crucifixo_halteres", "Crucifixo com halteres", CHEST,
            equipment = DUMBBELLS, description = "Deitado, abra os braços com cotovelos levemente flexionados e feche em arco sobre o peito."),
        ex("crucifixo_maquina", "Crucifixo na máquina", CHEST,
            equipment = MACHINE, description = "Sentado no peck deck, aproxime os braços à frente do peito mantendo os cotovelos fixos."),
        ex("crossover", "Crossover na polia", CHEST,
            equipment = CABLE, description = "Entre as polias altas, puxe os cabos em arco até as mãos se encontrarem à frente do quadril."),
        ex("flexao_bracos", "Flexão de braços", CHEST, TRICEPS, SHOULDERS,
            description = "Com o corpo alinhado, desça o peito até perto do chão e empurre. A carga é o peso adicional."),
        ex("paralelas", "Mergulho nas paralelas", CHEST, TRICEPS, SHOULDERS,
            description = "Nas barras paralelas, desça flexionando os cotovelos com o tronco inclinado e suba."),
        ex("pullover_halter", "Pullover com halter", CHEST, BACK,
            equipment = DUMBBELL, description = "Deitado, leve o halter atrás da cabeça com os braços quase estendidos e retorne sobre o peito."),

        // Costas
        ex("puxada_frontal", "Puxada frontal", BACK, BICEPS,
            equipment = CABLE, description = "Sentado na polia alta, puxe a barra até a parte alta do peito aproximando as escápulas."),
        ex("barra_fixa", "Barra fixa", BACK, BICEPS,
            description = "Pendurado na barra, puxe até o queixo passar a barra. A carga é o peso adicional."),
        ex("remada_curvada", "Remada curvada com barra", BACK, BICEPS,
            equipment = BARBELL, description = "Com o tronco inclinado e coluna neutra, puxe a barra até o abdômen."),
        ex("remada_baixa", "Remada baixa na polia", BACK, BICEPS,
            equipment = CABLE, description = "Sentado, puxe o triângulo até o abdômen mantendo o tronco estável."),
        ex("remada_unilateral", "Remada unilateral com halter", BACK, BICEPS,
            equipment = DUMBBELL, description = "Com um joelho e uma mão no banco, puxe o halter até o quadril.", unilateral = true),
        ex("remada_cavalinho", "Remada cavalinho", BACK, BICEPS,
            equipment = BARBELL, description = "Com o tronco inclinado sobre a barra T, puxe a pegada até o peito."),
        ex("pulldown_bracos_estendidos", "Pulldown com braços estendidos na polia", BACK,
            equipment = CABLE, description = "Em pé na polia alta, leve a barra até as coxas com os cotovelos quase estendidos."),
        ex("levantamento_terra", "Levantamento terra", BACK, GLUTES, HAMSTRINGS,
            equipment = BARBELL, description = "Com a barra junto às canelas e coluna neutra, levante estendendo quadril e joelhos juntos."),
        ex("hiperextensao_lombar", "Hiperextensão lombar no banco", BACK, GLUTES,
            description = "No banco romano, desça o tronco e suba até alinhá-lo com as pernas."),

        // Trapézio e ombros
        ex("encolhimento_halteres", "Encolhimento com halteres", TRAPS,
            equipment = DUMBBELLS, description = "Em pé, eleve os ombros em direção às orelhas sem flexionar os cotovelos."),
        ex("remada_alta", "Remada alta com barra", SHOULDERS, TRAPS,
            equipment = BARBELL, description = "Em pé, puxe a barra junto ao corpo até a altura do peito com os cotovelos acima das mãos."),
        ex("desenvolvimento_halteres", "Desenvolvimento com halteres", SHOULDERS, TRICEPS,
            equipment = DUMBBELLS, description = "Sentado, empurre os halteres da altura das orelhas até estender os cotovelos."),
        ex("desenvolvimento_militar", "Desenvolvimento militar com barra", SHOULDERS, TRICEPS,
            equipment = BARBELL, description = "Em pé, empurre a barra da altura das clavículas até acima da cabeça."),
        ex("elevacao_lateral", "Elevação lateral", SHOULDERS,
            equipment = DUMBBELLS, description = "Em pé, eleve os halteres lateralmente até a altura dos ombros."),
        ex("elevacao_frontal", "Elevação frontal", SHOULDERS,
            equipment = DUMBBELLS, description = "Em pé, eleve os halteres à frente do corpo até a altura dos ombros."),
        ex("crucifixo_inverso", "Crucifixo inverso", SHOULDERS, BACK,
            description = "Com o tronco inclinado ou na máquina, abra os braços para trás contraindo a parte posterior do ombro."),
        ex("face_pull", "Face pull na polia", SHOULDERS, TRAPS,
            equipment = CABLE, description = "Com a corda na polia alta, puxe em direção ao rosto afastando as mãos no final."),

        // Bíceps e antebraço
        ex("rosca_direta", "Rosca direta com barra", BICEPS,
            equipment = BARBELL, description = "Em pé, flexione os cotovelos levando a barra até os ombros sem balançar o tronco."),
        ex("rosca_alternada", "Rosca alternada com halteres", BICEPS,
            equipment = DUMBBELLS, description = "Em pé, flexione um braço de cada vez girando a palma para cima durante a subida.", unilateral = true),
        ex("rosca_martelo", "Rosca martelo", BICEPS, FOREARMS,
            equipment = DUMBBELLS, description = "Em pé, flexione os cotovelos com as palmas voltadas uma para a outra."),
        ex("rosca_scott", "Rosca Scott", BICEPS,
            description = "Com os braços apoiados no banco Scott, flexione os cotovelos sem tirar os braços do apoio."),
        ex("rosca_concentrada", "Rosca concentrada", BICEPS,
            equipment = DUMBBELL, description = "Sentado, com o cotovelo apoiado na coxa, flexione o braço levando o halter ao ombro.", unilateral = true),
        ex("rosca_punho", "Rosca de punho", FOREARMS,
            description = "Com os antebraços apoiados, flexione apenas os punhos levantando a carga."),

        // Tríceps
        ex("triceps_polia", "Tríceps na polia", TRICEPS,
            equipment = CABLE, description = "Em pé na polia alta, estenda os cotovelos mantendo os braços junto ao corpo."),
        ex("triceps_corda", "Tríceps corda na polia", TRICEPS,
            equipment = CABLE, description = "Com a corda na polia alta, estenda os cotovelos afastando as mãos no final."),
        ex("triceps_frances", "Tríceps francês", TRICEPS,
            equipment = DUMBBELL, description = "Com o halter atrás da cabeça, estenda os cotovelos mantendo os braços apontados para cima."),
        ex("triceps_testa", "Tríceps testa com barra", TRICEPS,
            equipment = BARBELL, description = "Deitado, desça a barra em direção à testa flexionando só os cotovelos e estenda."),
        ex("mergulho_banco", "Mergulho no banco", TRICEPS, CHEST,
            description = "Com as mãos apoiadas num banco atrás do corpo, desça flexionando os cotovelos e suba."),

        // Quadríceps
        ex("agachamento_livre", "Agachamento livre", QUADS, GLUTES,
            equipment = BARBELL, description = "Com a barra nas costas, agache até as coxas ficarem paralelas ao chão e suba."),
        ex("agachamento_frontal", "Agachamento frontal", QUADS, GLUTES,
            equipment = BARBELL, description = "Com a barra apoiada na frente dos ombros, agache mantendo o tronco ereto."),
        ex("agachamento_bulgaro", "Agachamento búlgaro", QUADS, GLUTES,
            description = "Com o pé de trás apoiado num banco, desça o quadril flexionando a perna da frente.", unilateral = true),
        ex("leg_press", "Leg press 45°", QUADS, GLUTES,
            equipment = MACHINE, description = "No leg press, desça a plataforma flexionando os joelhos e empurre sem travar no final."),
        ex("hack", "Agachamento no hack", QUADS, GLUTES,
            equipment = MACHINE, description = "Com as costas apoiadas no hack, agache e suba empurrando a plataforma com os pés."),
        ex("cadeira_extensora", "Cadeira extensora", QUADS,
            equipment = MACHINE, description = "Sentado na máquina, estenda os joelhos até as pernas ficarem retas."),
        ex("afundo_halteres", "Afundo com halteres", QUADS, GLUTES,
            equipment = DUMBBELLS, description = "Dê um passo à frente e desça até o joelho de trás quase tocar o chão."),

        // Posteriores de coxa
        ex("mesa_flexora", "Mesa flexora", HAMSTRINGS,
            equipment = MACHINE, description = "Deitado de bruços na máquina, flexione os joelhos levando os calcanhares em direção ao glúteo."),
        ex("cadeira_flexora", "Cadeira flexora", HAMSTRINGS,
            equipment = MACHINE, description = "Sentado na máquina, flexione os joelhos empurrando o apoio para baixo."),
        ex("stiff", "Stiff", HAMSTRINGS, GLUTES,
            equipment = BARBELL, description = "Com os joelhos quase estendidos, desça a barra junto às pernas inclinando o quadril para trás."),
        ex("terra_romeno", "Levantamento terra romeno", HAMSTRINGS, GLUTES, BACK,
            equipment = BARBELL, description = "Com joelhos levemente flexionados, desça a barra até o meio das canelas e suba estendendo o quadril."),

        // Glúteos, adutores e abdutores
        ex("elevacao_pelvica", "Elevação pélvica", GLUTES, HAMSTRINGS,
            equipment = BARBELL, description = "Com as costas apoiadas no banco e a barra no quadril, eleve o quadril até alinhar o tronco."),
        ex("gluteo_maquina", "Glúteo na máquina", GLUTES,
            equipment = MACHINE, description = "Na máquina de coice, estenda o quadril empurrando o apoio para trás."),
        ex("cadeira_abdutora", "Cadeira abdutora", ABDUCTORS, GLUTES,
            equipment = MACHINE, description = "Sentado na máquina, afaste as pernas contra a resistência."),
        ex("cadeira_adutora", "Cadeira adutora", ADDUCTORS,
            equipment = MACHINE, description = "Sentado na máquina, aproxime as pernas contra a resistência."),

        // Panturrilhas
        ex("panturrilha_em_pe", "Panturrilha em pé", CALVES,
            equipment = MACHINE, description = "Em pé na máquina, eleve os calcanhares o máximo possível e desça alongando."),
        ex("panturrilha_sentado", "Panturrilha sentado", CALVES,
            equipment = MACHINE, description = "Sentado com o apoio sobre os joelhos, eleve os calcanhares e desça alongando."),
        ex("panturrilha_leg_press", "Panturrilha no leg press", CALVES,
            equipment = MACHINE, description = "No leg press, apoie a ponta dos pés na plataforma e empurre estendendo os tornozelos."),

        // Abdômen
        ex("abdominal_polia", "Abdominal na polia", ABS,
            equipment = CABLE, description = "Ajoelhado na polia alta, flexione o tronco levando os cotovelos em direção aos joelhos."),
        ex("abdominal_crunch", "Abdominal crunch", ABS,
            description = "Deitado com os joelhos flexionados, eleve os ombros do chão contraindo o abdômen."),
        ex("elevacao_pernas", "Elevação de pernas", ABS,
            description = "Deitado ou pendurado, eleve as pernas estendidas até formar um ângulo de 90° com o tronco."),
        // S16 (catálogo v2): exercícios por tempo.
        ex("prancha", "Prancha", ABS,
            description = "Apoiado nos antebraços e na ponta dos pés, mantenha o corpo alinhado da cabeça aos calcanhares.",
            tracking = TrackingType.TIME, since = 2),
        ex("prancha_lateral", "Prancha lateral", ABS,
            description = "De lado, apoiado em um antebraço e na lateral do pé, mantenha o quadril elevado e o corpo alinhado.",
            tracking = TrackingType.TIME, unilateral = true, since = 2),
    ) + nativeExercisesV3
}
