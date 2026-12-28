package fr.emu129.network.game;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.JobNotification;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.JobResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.Tip;

/** Traduit pour le client : les métiers : expérience, récolte, artisanat, forgemagie. */
final class JobNotificationTranslator {

    /** « Tu as appris le métier %1. » */
    static final String JOB_LEARNED = "02";
    /** « Vous avez déjà appris ce métier. » */
    static final String JOB_ALREADY_KNOWN = "111";
    /** « Il faut être au moins niveau %1 dans tous ses métiers pour en apprendre un autre. » */
    static final String OTHER_JOBS_TOO_LOW = "18";
    /** « La magie n'a pas parfaitement fonctionné, une des caractéristiques de l'objet a baissé en puissance. » */
    static final String FORGE_NEUTRAL_SUCCESS = "0194";
    /** « Malgré vos talents, la magie n'opère pas et vous sentez l'échec de la transformation. » */
    static final String FORGE_FAILURE = "0183";
    /** Le même échec, « ainsi que la diminution de la puissance de l'objet. » */
    static final String FORGE_FAILURE_WITH_LOSS = "0117";
    /** « Impossible d'apprendre le métier %1. » */
    static final String JOB_NOT_LEARNABLE = "16";

    private final MessageSink sink;

    JobNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(JobNotification notification) {
        switch (notification) {
            case JobNotification.JobsShown shown -> InGameMapper.toJobBook(shown.jobs()).forEach(sink::send);
            case JobNotification.JobExperienceChanged changed ->
                    sink.send(InGameMapper.toJobExperience(changed.jobs()));
            case JobNotification.JobLearned learned -> {
                sink.send(new ChatResponse.InfoMessage(JOB_LEARNED, String.valueOf(learned.jobId())));
                sink.send(new MapResponse.TipShown(Tip.RESOURCE_GATHERING));
            }
            case JobNotification.JobLearningRefused refused -> sink.send(switch (refused.refusal()) {
                case ALREADY_KNOWN -> new ChatResponse.InfoMessage(JOB_ALREADY_KNOWN, "");
                case OTHER_JOBS_TOO_LOW -> new ChatResponse.InfoMessage(OTHER_JOBS_TOO_LOW,
                        String.valueOf(CharacterJobs.LEVEL_FOR_ANOTHER_JOB));
                case BASE_JOB_TOO_LOW -> new ChatResponse.InfoMessage(JOB_NOT_LEARNABLE,
                        String.valueOf(refused.jobId()));
            });
            case JobNotification.JobLevelReached reached ->
                    sink.send(new JobResponse.JobLevelReached(reached.jobId(), reached.level()));
            case JobNotification.JobForgotten forgotten -> sink.send(new JobResponse.JobRemoved(forgotten.jobId()));
            case JobNotification.CurrentJobChanged current -> sink.send(new JobResponse.CurrentJob(current.jobId()));
            case JobNotification.HarvestedQuantityShown shown ->
                    sink.send(new MapResponse.HarvestedQuantity(shown.characterId().value(), shown.quantity()));
            case JobNotification.JointCraftChanged changed ->
                    JointCraftHandler.toMessages(changed.event()).forEach(sink::send);
            case JobNotification.CraftEnded ended -> sink.send(new JobResponse.CraftResult(
                    JobResponse.CraftResult.Outcome.valueOf(ended.result().name()), ended.templateId()));
            case JobNotification.ForgemagicApplied applied -> forgemagicMessage(applied)
                    .ifPresent(message -> sink.send(new ChatResponse.InfoMessage(message, "")));
            case JobNotification.CraftLoopProgressed progressed ->
                    sink.send(new JobResponse.CraftLoopProgress(progressed.done(), progressed.total()));
            case JobNotification.CraftQuantityChanged changed ->
                    sink.send(new JobResponse.CraftQuantity(changed.quantity()));
            case JobNotification.CraftLoopStarted started ->
                    sink.send(new JobResponse.CraftLoopStart(started.total()));
            case JobNotification.CraftLoopEnded ended -> sink.send(new JobResponse.CraftLoopEnd(ended.end().code()));
        }
    }

    /** Le message d'une rune passée ; aucun pour une réussite critique. */
    static Optional<String> forgemagicMessage(JobNotification.ForgemagicApplied applied) {
        return switch (applied.outcome()) {
            case CRITICAL_SUCCESS -> Optional.empty();
            case NEUTRAL_SUCCESS -> Optional.of(FORGE_NEUTRAL_SUCCESS);
            case FAILURE -> Optional.of(applied.lostPower() ? FORGE_FAILURE_WITH_LOSS : FORGE_FAILURE);
        };
    }
}
