package com.example.data.ai

import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.MusicMood
import com.example.data.model.ProjectStatus
import com.example.data.model.SceneGenerationMode
import com.example.data.model.SceneStatus
import com.example.data.model.SfxType
import com.example.data.model.StoryIdea
import com.example.data.model.VideoLanguage
import com.example.data.model.VisualStyle
import com.example.engine.CostEstimator

/**
 * Sample implementation used because Firebase AI Logic was not enabled.
 * All outputs are clearly labeled as sample blueprints with zero fake video rendering.
 * Replace this binding with a FirebaseAiRepository once Firebase is enabled.
 */
class PlaceholderAiRepository : AiRepository {

    override val isLiveAiConfigured: Boolean = false

    override val noticeMessage: String =
        "Sample mode: Connect Firebase AI Logic for live Gemini script generation and a Veo + FFmpeg backend for real MP4 video rendering."

    override suspend fun suggestViralIdeas(language: VideoLanguage): List<StoryIdea> {
        return when (language) {
            VideoLanguage.HINDI -> listOf(
                StoryIdea(
                    title = "What if dinosaurs returned to India?",
                    hook = "दिल्ली और मुंबई की सड़कों पर अगर अचानक T-Rex आ जाए तो पहले 24 घंटे कैसे होंगे?",
                    suggestedStyle = VisualStyle.CINEMATIC,
                ),
                StoryIdea(
                    title = "Inside the Hidden Mystery of Kailasa Temple",
                    hook = "एक ही पहाड़ को ऊपर से नीचे काटकर बनाया गया मंदिर — आधुनिक विज्ञान भी हैरान है।",
                    suggestedStyle = VisualStyle.MYSTERY,
                ),
                StoryIdea(
                    title = "If the Internet Disappeared for 7 Days",
                    hook = "कल्पना कीजिए सुबह 7 बजे पूरी दुनिया का इंटरनेट हमेशा के लिए बंद हो जाए।",
                    suggestedStyle = VisualStyle.DOCUMENTARY,
                ),
                StoryIdea(
                    title = "A Desi Dad Gets Trapped Inside a Video Game",
                    hook = "पापा ने कहा था 'गेम खेलना आसान है' — और अगले ही सेकंड वो बॉस लेवल में थे!",
                    suggestedStyle = VisualStyle.COMEDY,
                ),
            )
            VideoLanguage.TELUGU -> listOf(
                StoryIdea(
                    title = "What if dinosaurs returned to India?",
                    hook = "ఒకవేళ ఈరోజు హైదరాబాద్ వీధుల్లో డైనోసార్లు మళ్లీ కనిపిస్తే ఏం జరుగుతుంది?",
                    suggestedStyle = VisualStyle.CINEMATIC,
                ),
                StoryIdea(
                    title = "Unexplained Science of Ancient Indian Architecture",
                    hook = "శతాబ్దాల క్రితం నిర్మించిన ఈ దేవాలయాల రహస్యం ఇంకా శాస్త్రవేత్తలకు అంతుచిక్కడం లేదు.",
                    suggestedStyle = VisualStyle.MYSTERY,
                ),
                StoryIdea(
                    title = "Earth Without Sunlight for 30 Days",
                    hook = "సూర్యుడు ఒక్క నెలపాటు అదృశ్యమైతే భూమిపై మానవాళి ఎలా బతుకుతుంది?",
                    suggestedStyle = VisualStyle.DOCUMENTARY,
                ),
            )
            VideoLanguage.ENGLISH -> listOf(
                StoryIdea(
                    title = "What if dinosaurs returned to India?",
                    hook = "From the monsoon forests of Kerala to the skyline of Mumbai — imagine the first 24 hours.",
                    suggestedStyle = VisualStyle.CINEMATIC,
                ),
                StoryIdea(
                    title = "The Engineering Secret Behind Kailasa Temple",
                    hook = "Carved top-down from a single volcanic cliff — engineers still debate how it was done.",
                    suggestedStyle = VisualStyle.MYSTERY,
                ),
                StoryIdea(
                    title = "What Happens If Oceans Dry Up Overnight?",
                    hook = "Beneath 4 kilometers of water lies the wildest landscape on Earth.",
                    suggestedStyle = VisualStyle.DOCUMENTARY,
                ),
                StoryIdea(
                    title = "A Time Traveler Tries Modern Indian Street Food",
                    hook = "He came for historical archives. He stayed for extra-spicy pani puri.",
                    suggestedStyle = VisualStyle.COMEDY,
                ),
            )
        }
    }

    override suspend fun generateFullBlueprint(request: GenerationRequest): GeneratedBlueprintResult {
        val cleanTopic = request.topic.trim().ifBlank { "What if dinosaurs returned to India?" }
        val totalScenes = request.duration.estimatedClipCount
        val clipSec = request.duration.clipDurationSec
        val cost = CostEstimator.estimate(request.duration, request.resolution)

        val characterAnchor = "Lead Narrator / Field Explorer (consistent dark tactical jacket, realistic lighting)"
        val environmentAnchor = "India modern-meets-cinematic landscape — atmospheric monsoon clouds, authentic city & nature textures"
        val accentPalette = listOf(0xFF8B5CF6L, 0xFF3B82F6L, 0xFF6366F1L, 0xFF0EA5E9L, 0xFFA855F7L)

        val cameraAngles = listOf(
            "Sweeping aerial drone establisher, slow push-in",
            "Low-angle anamorphic hero tracking shot",
            "Intimate handheld documentary close-up",
            "Parallax dolly lateral reveal with volumetric haze",
            "Dramatic rack focus foreground-to-horizon",
            "Wide locked-off cinematic tableau with atmospheric motion",
        )
        val transitions = listOf(
            "Cross-dissolve (0.4s)",
            "Whip-pan match cut",
            "L-cut audio bridge + soft fade",
            "Zoom-through silhouette cut",
            "Hard beat cut on percussion hit",
        )

        val scenes = (1..totalScenes).map { index ->
            val progress = index.toFloat() / totalScenes.toFloat()
            val act = when {
                index <= 3 -> "ACT 1 • OPENING HOOK"
                progress < 0.30f -> "ACT 2 • WORLD SETUP"
                progress < 0.58f -> "ACT 3 • ESCALATION"
                progress < 0.80f -> "ACT 4 • CLIMAX"
                else -> "ACT 5 • ENDING"
            }

            val mood = when (request.visualStyle) {
                VisualStyle.COMEDY -> MusicMood.COMEDY
                VisualStyle.MYSTERY -> MusicMood.SUSPENSE
                VisualStyle.DOCUMENTARY -> if (progress in 0.58f..0.85f) MusicMood.SUSPENSE else MusicMood.AMBIENT
                VisualStyle.CINEMATIC, VisualStyle.ANIMATION -> when {
                    index <= 3 || progress in 0.58f..0.82f -> MusicMood.SUSPENSE
                    progress >= 0.82f -> MusicMood.CINEMATIC
                    else -> MusicMood.AMBIENT
                }
            }

            val sfx = when {
                index == 1 -> SfxType.BOOM
                progress in 0.58f..0.80f && index % 3 == 0 -> SfxType.ROAR
                index % 4 == 0 -> SfxType.WHOOSH
                index % 5 == 0 -> SfxType.CLICK
                index % 2 == 0 -> SfxType.CROWD
                else -> SfxType.RAIN_WIND
            }

            val isDialogueCharacter = index % 4 == 0
            val charName = if (isDialogueCharacter) {
                when (request.language) {
                    VideoLanguage.HINDI -> "डॉ. आरव (वैज्ञानिक)"
                    VideoLanguage.TELUGU -> "డా. ఆరవ్ (శాస్త్రవేత్త)"
                    VideoLanguage.ENGLISH -> "Dr. Aarav (Specialist)"
                }
            } else {
                when (request.language) {
                    VideoLanguage.HINDI -> "मुख्य कथावाचक"
                    VideoLanguage.TELUGU -> "ప్రధాన కథకుడు"
                    VideoLanguage.ENGLISH -> "Main Narrator"
                }
            }

            val voiceLabel = if (isDialogueCharacter) {
                "Secondary Character • Clear tense delivery"
            } else {
                "${request.voiceGender.label} • ${request.voiceGender.ttsProfileHint}"
            }

            val narration = buildSceneNarration(
                language = request.language,
                topic = cleanTopic,
                sceneNumber = index,
                totalScenes = totalScenes,
                progress = progress,
                isCharacter = isDialogueCharacter,
            )

            val sceneTitle = buildSceneTitle(index, totalScenes, progress, cleanTopic)
            val generationMode = if (index == 1 || index % 5 == 1) {
                SceneGenerationMode.TEXT_TO_VIDEO
            } else {
                SceneGenerationMode.IMAGE_TO_VIDEO
            }

            val envAudio = when (sfx) {
                SfxType.RAIN_WIND -> "Soft monsoon wind, distant thunder roll"
                SfxType.CROWD -> "Subtle city street murmur, distant sirens"
                SfxType.ROAR -> "Low sub-bass rumble, glass vibration"
                SfxType.BOOM -> "Deep cinematic impact tail"
                SfxType.CLICK -> "Subtle rhythmic pulse, studio silence"
                SfxType.WHOOSH -> "Clean stereo air sweep"
            }

            SceneEntity(
                projectId = 0L,
                sceneNumber = index,
                actLabel = act,
                title = sceneTitle,
                startTimeSec = (index - 1) * clipSec,
                durationSec = clipSec,
                narrationText = narration,
                characterName = charName,
                characterVoiceLabel = voiceLabel,
                veoPrompt = "[SAMPLE VEO PROMPT] Scene $index/$totalScenes — $cleanTopic ($sceneTitle). " +
                    "${cameraAngles[index % cameraAngles.size]}. ${request.visualStyle.promptSuffix}. " +
                    "16:9 ${request.resolution.label}. Continuity anchor: $environmentAnchor.",
                cameraDirection = cameraAngles[index % cameraAngles.size],
                transitionType = transitions[index % transitions.size],
                generationModeName = generationMode.name,
                referenceAnchor = if (generationMode == SceneGenerationMode.IMAGE_TO_VIDEO) {
                    "Ref: Keyframe #${((index - 1) / 5) * 5 + 1} • $characterAnchor"
                } else {
                    "Master establisher keyframe for next 4 clips"
                },
                musicMoodName = mood.name,
                sfxTypeName = sfx.name,
                environmentAudio = envAudio,
                musicDuckingDb = mood.volumeDb,
                statusName = SceneStatus.SCRIPT_DRAFT.name,
                retryCount = 0,
                accentHueHex = accentPalette[index % accentPalette.size],
            )
        }

        val hookText = scenes.firstOrNull()?.narrationText.orEmpty()
        val endingText = scenes.lastOrNull()?.narrationText.orEmpty()

        val project = VideoProjectEntity(
            title = cleanTopic.take(64),
            topic = cleanTopic,
            hookOpening = hookText,
            endingSummary = endingText,
            languageName = request.language.name,
            durationName = request.duration.name,
            resolutionName = request.resolution.name,
            visualStyleName = request.visualStyle.name,
            voiceGenderName = request.voiceGender.name,
            statusName = ProjectStatus.BACKEND_REQUIRED.name,
            referenceGuide = "$characterAnchor | $environmentAnchor",
            isSampleOutput = true,
            estimatedCostUsd = cost.totalEstimatedUsd,
        )

        return GeneratedBlueprintResult(
            project = project,
            scenes = scenes,
            isLiveAi = false,
            providerNotice = noticeMessage,
        )
    }

    override suspend fun regenerateScene(
        project: VideoProjectEntity,
        existingScene: SceneEntity,
    ): SceneEntity {
        val altNumber = existingScene.retryCount + 1
        val newNarration = when (project.language) {
            VideoLanguage.HINDI ->
                "[SAMPLE REWRITE #$altNumber] दृश्य ${existingScene.sceneNumber}: '${project.topic}' की कहानी यहाँ एक चौंकाने वाला मोड़ लेती है — माहौल शांत है, पर खतरा ठीक सामने खड़ा है।"
            VideoLanguage.TELUGU ->
                "[SAMPLE REWRITE #$altNumber] దృశ్యం ${existingScene.sceneNumber}: '${project.topic}' కథ ఇక్కడ అనూహ్య మలుపు తిరుగుతుంది — వాతావరణం నిశ్శబ్దంగా ఉన్నా ఉత్కంఠ పెరుగుతోంది."
            VideoLanguage.ENGLISH ->
                "[SAMPLE REWRITE #$altNumber] Scene ${existingScene.sceneNumber}: A sharper cinematic beat for '${project.topic}' — camera holds on the quiet tension before the sudden reveal."
        }
        return existingScene.copy(
            narrationText = newNarration,
            veoPrompt = "[SAMPLE VEO PROMPT v${altNumber + 1}] Alternate angle for Scene ${existingScene.sceneNumber}: ${project.topic}. " +
                "Slow push-in dolly shot, dramatic side-rim lighting, ${project.visualStyle.promptSuffix}.",
            retryCount = altNumber,
            statusName = SceneStatus.SCRIPT_DRAFT.name,
        )
    }

    private fun buildSceneTitle(
        index: Int,
        total: Int,
        progress: Float,
        topic: String,
    ): String {
        val shortTopic = topic.split(" ").take(3).joinToString(" ")
        return when {
            index == 1 -> "Cold Open — $shortTopic"
            index == 2 -> "The First Anomaly"
            index == 3 -> "Stakes Revealed"
            progress < 0.25f -> "Setting the Stage #$index"
            progress < 0.45f -> "Rising Discovery #$index"
            progress < 0.60f -> "First Turning Point #$index"
            progress < 0.80f -> "Peak Conflict #$index"
            index == total -> "Final Reflection & Outro"
            else -> "Aftermath & Resolution #$index"
        }
    }

    private fun buildSceneNarration(
        language: VideoLanguage,
        topic: String,
        sceneNumber: Int,
        totalScenes: Int,
        progress: Float,
        isCharacter: Boolean,
    ): String {
        return when (language) {
            VideoLanguage.HINDI -> when {
                sceneNumber == 1 ->
                    "ज़रा सोचिए... अगर '$topic' आज ही हकीकत बन जाए, तो पहले साठ सेकंड में दुनिया की सबसे बड़ी कहानी शुरू हो जाएगी।"
                sceneNumber == 2 ->
                    "आसमान का रंग अचानक बदलने लगा है और पूरे शहर में एक अजीब सी खामोशी छा गई है।"
                sceneNumber == 3 ->
                    "ये कोई फिल्म का सीन नहीं है — हम आज इसी सवाल का जवाब पूरे विस्तार और सिनेमाई अंदाज़ में देखेंगे।"
                isCharacter ->
                    "यकीन नहीं हो रहा! रडार पर जो दिख रहा है वह पिछली सारी गणनाओं से बिल्कुल अलग है। हमें तुरंत फैसला लेना होगा।"
                progress < 0.35f ->
                    "दृश्य $sceneNumber: शुरुआत में किसी ने इसे गंभीरता से नहीं लिया, लेकिन जैसे-जैसे सबूत सामने आए, तस्वीर बदलती गई।"
                progress < 0.60f ->
                    "दृश्य $sceneNumber: अब हालात सामान्य नहीं रहे — हर बीतते पल के साथ चुनौती बड़ी और रहस्य और गहरा होता जा रहा है।"
                progress < 0.82f ->
                    "दृश्य $sceneNumber: यही वह निर्णायक मोड़ है जहाँ विज्ञान, साहस और रणनीति की असली परीक्षा होती है।"
                sceneNumber == totalScenes ->
                    "तो '$topic' का सबसे बड़ा सबक यही है कि भविष्य हमेशा कल्पना से ज़्यादा तेज़ी से बदलता है। वीडियो पसंद आया तो लाइक और सब्सक्राइब ज़रूर करें।"
                else ->
                    "दृश्य $sceneNumber: तूफान शांत होने के बाद जो नया संसार सामने आता है, वह पहले जैसा कभी नहीं होगा।"
            }
            VideoLanguage.TELUGU -> when {
                sceneNumber == 1 ->
                    "ఒక్కసారి ఊహించండి... '$topic' ఈరోజే నిజమైతే మొదటి అరవై సెకన్లలో ప్రపంచం మొత్తం ఎలా మారిపోతుంది?"
                sceneNumber == 2 ->
                    "ఆకాశం రంగు మారుతోంది, నగరం మొత్తం ఒక్కసారిగా నిశ్శబ్దంగా మారిపోయింది."
                isCharacter ->
                    "నమ్మలేకపోతున్నాను! రాడార్‌లో కనిపిస్తున్న సంకేతాలు మనం ఊహించిన దానికంటే చాలా భిన్నంగా ఉన్నాయి."
                progress < 0.45f ->
                    "దృశ్యం $sceneNumber: మొదట ఎవరూ దీన్ని పట్టించుకోలేదు, కానీ ఆధారాలు బయటపడటంతో అసలు కథ మొదలైంది."
                progress < 0.82f ->
                    "దృశ్యం $sceneNumber: ఇదే అత్యంత కీలకమైన మలుపు — ప్రతి సెకనులో ఉత్కంఠ రెట్టింపు అవుతోంది."
                sceneNumber == totalScenes ->
                    "'$topic' మనకు ఒకే సత్యం గుర్తు చేస్తుంది — భవిష్యత్తు ఎప్పుడూ ఊహలకంటే వేగంగా మారుతుంది. ఇలాంటి కథల కోసం సబ్‌స్క్రైబ్ చేయండి."
                else ->
                    "దృశ్యం $sceneNumber: ఈ అనుభవం తర్వాత ప్రపంచాన్ని చూసే విధానం శాశ్వతంగా మారిపోయింది."
            }
            VideoLanguage.ENGLISH -> when {
                sceneNumber == 1 ->
                    "Imagine waking up tomorrow and discovering that '$topic' just became front-page reality."
                sceneNumber == 2 ->
                    "The skyline falls unusually quiet as distant alarms ripple across the horizon."
                sceneNumber == 3 ->
                    "Over the next few minutes, we break down every dramatic twist — second by second."
                isCharacter ->
                    "The readings are off the charts. Whatever triggered this didn't follow any model we've ever built."
                progress < 0.35f ->
                    "Scene $sceneNumber: At first, experts dismissed the reports. Then the footage started pouring in."
                progress < 0.60f ->
                    "Scene $sceneNumber: Every choice carries real stakes now, and the tension refuses to let up."
                progress < 0.82f ->
                    "Scene $sceneNumber: This is the climax — where bold strategy meets unstoppable momentum."
                sceneNumber == totalScenes ->
                    "That leaves us with one unforgettable question about '$topic'. Subscribe for the next deep dive."
                else ->
                    "Scene $sceneNumber: As the dust finally settles, a completely transformed world comes into focus."
            }
        }
    }
}
