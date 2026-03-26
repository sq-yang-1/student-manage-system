package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class RecommendationEngineService {

    private static final long SNAPSHOT_STALE_MINUTES = 30L;

    private final JobPostService jobPostService;
    private final UnitService unitService;
    private final GetJobInfoService getJobInfoService;
    private final StuInfoService stuInfoService;
    private final ResumeDeliveryService resumeDeliveryService;
    private final JobBehaviorService jobBehaviorService;
    private final StudentUnitMessageService messageService;
    private final RecommendationSnapshotService recommendationSnapshotService;

    public RecommendationEngineService(
            JobPostService jobPostService,
            UnitService unitService,
            GetJobInfoService getJobInfoService,
            StuInfoService stuInfoService,
            ResumeDeliveryService resumeDeliveryService,
            JobBehaviorService jobBehaviorService,
            StudentUnitMessageService messageService,
            RecommendationSnapshotService recommendationSnapshotService
    ) {
        this.jobPostService = jobPostService;
        this.unitService = unitService;
        this.getJobInfoService = getJobInfoService;
        this.stuInfoService = stuInfoService;
        this.resumeDeliveryService = resumeDeliveryService;
        this.jobBehaviorService = jobBehaviorService;
        this.messageService = messageService;
        this.recommendationSnapshotService = recommendationSnapshotService;
    }

    public record WeightedReason(String reason, int weight) {
    }

    public record RecommendationResult(
            JobPost job,
            Unit unit,
            int contentScore,
            int collaborativeScore,
            int offlineScore,
            int onlineScore,
            int finalScore,
            List<WeightedReason> reasonWeights
    ) {
    }

    public List<RecommendationResult> recommendForStudent(Integer studentId, int limit) {
        ensureSnapshots(studentId);

        Map<Integer, Unit> unitById = new HashMap<>();
        List<JobPost> jobs = activeJobs();
        for (JobPost job : jobs) {
            unitById.put(job.getUnitId(), unitService.getById(job.getUnitId()));
        }

        Map<Integer, RecommendationSnapshot> snapshotByJob = new HashMap<>();
        recommendationSnapshotService.list(new LambdaQueryWrapper<RecommendationSnapshot>()
                        .eq(RecommendationSnapshot::getStudentId, studentId))
                .forEach(snapshot -> snapshotByJob.put(snapshot.getJobId(), snapshot));

        Set<Integer> deliveredUnitIds = new HashSet<>();
        Set<String> deliveredUnitTypes = new HashSet<>();
        resumeDeliveryService.list(new LambdaQueryWrapper<ResumeDelivery>()
                        .eq(ResumeDelivery::getStudentId, studentId))
                .forEach(delivery -> {
                    deliveredUnitIds.add(delivery.getUnitId());
                    Unit unit = unitById.get(delivery.getUnitId());
                    if (unit != null && StringUtils.hasText(unit.getUnitType())) {
                        deliveredUnitTypes.add(unit.getUnitType().trim().toLowerCase());
                    }
                });

        Set<Integer> messagedUnitIds = new HashSet<>();
        messageService.list(new LambdaQueryWrapper<StudentUnitMessage>()
                        .eq(StudentUnitMessage::getStudentId, studentId))
                .forEach(message -> messagedUnitIds.add(message.getUnitId()));

        List<RecommendationResult> results = new ArrayList<>();
        for (JobPost job : jobs) {
            RecommendationSnapshot snapshot = snapshotByJob.get(job.getJobId());
            if (snapshot == null) {
                continue;
            }
            Unit unit = unitById.get(job.getUnitId());
            if (unit == null) {
                continue;
            }

            int onlineScore = 0;
            List<WeightedReason> reasons = new ArrayList<>();
            int contentScore = toPercent(snapshot.getContentScore());
            int collaborativeScore = toPercent(snapshot.getCollaborativeScore());
            int offlineScore = toPercent(snapshot.getOfflineScore());

            if (contentScore > 0) {
                reasons.add(new WeightedReason("离线向量匹配", Math.max(8, Math.min(35, contentScore / 2))));
            }
            if (collaborativeScore > 0) {
                reasons.add(new WeightedReason("Item-CF协同兴趣相似", Math.max(6, Math.min(30, collaborativeScore / 2))));
            }

            if (job.getCreatedAt() != null) {
                long days = Math.max(0, ChronoUnit.DAYS.between(job.getCreatedAt(), LocalDateTime.now()));
                if (days <= 7) {
                    onlineScore += 6;
                    reasons.add(new WeightedReason("近期发布岗位", 6));
                } else if (days <= 30) {
                    onlineScore += 3;
                    reasons.add(new WeightedReason("近期发布岗位", 3));
                }
            }

            if (deliveredUnitIds.contains(job.getUnitId())) {
                onlineScore += 10;
                reasons.add(new WeightedReason("历史投递单位回流", 10));
            }
            if (messagedUnitIds.contains(job.getUnitId())) {
                onlineScore += 8;
                reasons.add(new WeightedReason("实时沟通意向增强", 8));
            }
            if (StringUtils.hasText(unit.getUnitType())
                    && deliveredUnitTypes.contains(unit.getUnitType().trim().toLowerCase())) {
                onlineScore += 6;
                reasons.add(new WeightedReason("同类单位偏好强化", 6));
            }

            int clickBoost = behaviorBonus(studentId, job.getJobId(), JobBehaviorType.CLICK, 8);
            if (clickBoost > 0) {
                onlineScore += clickBoost;
                reasons.add(new WeightedReason("近期点击行为反馈", clickBoost));
            }
            int deliverBoost = behaviorBonus(studentId, job.getJobId(), JobBehaviorType.DELIVER, 12);
            if (deliverBoost > 0) {
                onlineScore += deliverBoost;
                reasons.add(new WeightedReason("历史投递行为反馈", deliverBoost));
            }
            int exposureBoost = behaviorBonus(studentId, job.getJobId(), JobBehaviorType.EXPOSURE, 3);
            if (exposureBoost > 0) {
                onlineScore += exposureBoost;
                reasons.add(new WeightedReason("曝光反馈修正", exposureBoost));
            }

            int finalScore = Math.min(100, (int) Math.round(offlineScore * 0.85D + onlineScore * 0.15D + onlineScore));
            results.add(new RecommendationResult(
                    job,
                    unit,
                    contentScore,
                    collaborativeScore,
                    offlineScore,
                    Math.min(100, onlineScore),
                    finalScore,
                    reasons
            ));
        }

        results.sort((left, right) -> Integer.compare(right.finalScore(), left.finalScore()));
        if (results.size() > limit) {
            return results.subList(0, limit);
        }
        return results;
    }

    public void rebuildStudentSnapshots(Integer studentId) {
        List<JobPost> jobs = activeJobs();
        Map<Integer, Map<String, Double>> jobVectors = new HashMap<>();
        Map<Integer, Double> contentRaw = new HashMap<>();
        Map<Integer, Double> collaborativeRaw = new HashMap<>();

        Map<String, Double> studentVector = studentVector(studentId);
        for (JobPost job : jobs) {
            Map<String, Double> vector = jobVector(job);
            jobVectors.put(job.getJobId(), vector);
            double cosine = cosine(studentVector, vector);
            double heuristic = heuristicContentBoost(studentId, job);
            contentRaw.put(job.getJobId(), Math.min(1D, cosine * 0.8D + heuristic * 0.2D));
        }

        Map<Integer, Map<Integer, Double>> studentInteractions = buildStudentInteractions();
        Map<Integer, Double> targetVector = studentInteractions.getOrDefault(studentId, Map.of());
        Map<Integer, Double> jobNorms = buildJobNorms(studentInteractions);
        Map<Long, Double> coOccurrence = buildCoOccurrence(studentInteractions);

        double maxCollaborative = 0D;
        for (JobPost candidate : jobs) {
            double raw = 0D;
            for (Map.Entry<Integer, Double> interacted : targetVector.entrySet()) {
                double similarity = similarity(interacted.getKey(), candidate.getJobId(), jobNorms, coOccurrence);
                raw += interacted.getValue() * similarity;
            }
            collaborativeRaw.put(candidate.getJobId(), raw);
            maxCollaborative = Math.max(maxCollaborative, raw);
        }

        recommendationSnapshotService.remove(new LambdaQueryWrapper<RecommendationSnapshot>()
                .eq(RecommendationSnapshot::getStudentId, studentId));

        List<RecommendationSnapshot> snapshots = new ArrayList<>();
        for (JobPost job : jobs) {
            double content = contentRaw.getOrDefault(job.getJobId(), 0D) * 100D;
            double collaborative = maxCollaborative <= 0 ? 0D : (collaborativeRaw.getOrDefault(job.getJobId(), 0D) / maxCollaborative) * 100D;
            if (targetVector.isEmpty()) {
                collaborative = 0D;
            }

            double offline = content * 0.6D + collaborative * 0.4D;
            RecommendationSnapshot snapshot = new RecommendationSnapshot();
            snapshot.setStudentId(studentId);
            snapshot.setJobId(job.getJobId());
            snapshot.setContentScore(round2(content));
            snapshot.setCollaborativeScore(round2(collaborative));
            snapshot.setOfflineScore(round2(offline));
            snapshot.setOnlineScore(0D);
            snapshot.setFinalScore(round2(offline));
            snapshot.setReasonSummary(targetVector.isEmpty()
                    ? "冷启动启发式召回 + VSM内容召回"
                    : "离线VSM召回 + Item-CF协同过滤");
            snapshot.setUpdatedAt(LocalDateTime.now());
            snapshots.add(snapshot);
        }
        if (!snapshots.isEmpty()) {
            recommendationSnapshotService.saveBatch(snapshots);
        }
    }

    public void invalidateStudent(Integer studentId) {
        recommendationSnapshotService.remove(new LambdaQueryWrapper<RecommendationSnapshot>()
                .eq(RecommendationSnapshot::getStudentId, studentId));
    }

    private void ensureSnapshots(Integer studentId) {
        List<JobPost> activeJobs = activeJobs();
        List<RecommendationSnapshot> snapshots = recommendationSnapshotService.list(new LambdaQueryWrapper<RecommendationSnapshot>()
                .eq(RecommendationSnapshot::getStudentId, studentId));
        boolean stale = snapshots.isEmpty()
                || snapshots.size() != activeJobs.size()
                || snapshots.stream().anyMatch(item -> item.getUpdatedAt() == null
                || ChronoUnit.MINUTES.between(item.getUpdatedAt(), LocalDateTime.now()) >= SNAPSHOT_STALE_MINUTES);
        if (stale) {
            rebuildStudentSnapshots(studentId);
        }
    }

    private List<JobPost> activeJobs() {
        return jobPostService.list(new LambdaQueryWrapper<JobPost>()
                .eq(JobPost::getStatus, 1)
                .orderByDesc(JobPost::getCreatedAt));
    }

    private Map<String, Double> studentVector(Integer studentId) {
        GetJobInfo jobInfo = getJobInfoService.getOne(new LambdaQueryWrapper<GetJobInfo>()
                .eq(GetJobInfo::getPersonId, studentId)
                .last("LIMIT 1"));
        StuInfo stuInfo = stuInfoService.getById(studentId);

        StringBuilder text = new StringBuilder();
        appendText(text, jobInfo == null ? null : jobInfo.getWorkPosition());
        appendText(text, jobInfo == null ? null : jobInfo.getType());
        appendText(text, jobInfo == null ? null : jobInfo.getWorkCity());
        appendText(text, jobInfo == null ? null : jobInfo.getEducation());
        appendText(text, jobInfo == null ? null : jobInfo.getStrong());
        appendText(text, jobInfo == null ? null : jobInfo.getExperience());
        appendText(text, jobInfo == null ? null : jobInfo.getIntroduction());
        appendText(text, jobInfo == null ? null : jobInfo.getOther());
        appendText(text, stuInfo == null ? null : stuInfo.getCol());
        appendText(text, stuInfo == null ? null : stuInfo.getClassName());
        appendText(text, stuInfo == null ? null : stuInfo.getTeacher());

        Map<String, Double> weights = tokenize(text.toString());
        if (weights.isEmpty()) {
            weights.put("cold_start", 1D);
        }
        return weights;
    }

    private Map<String, Double> jobVector(JobPost job) {
        Unit unit = unitService.getById(job.getUnitId());
        StringBuilder text = new StringBuilder();
        appendText(text, job.getTitle());
        appendText(text, job.getJobType());
        appendText(text, job.getCity());
        appendText(text, job.getEducation());
        appendText(text, job.getDescription());
        appendText(text, unit == null ? null : unit.getUnitName());
        appendText(text, unit == null ? null : unit.getUnitType());
        appendText(text, unit == null ? null : unit.getCity());
        return tokenize(text.toString());
    }

    private double heuristicContentBoost(Integer studentId, JobPost job) {
        GetJobInfo info = getJobInfoService.getOne(new LambdaQueryWrapper<GetJobInfo>()
                .eq(GetJobInfo::getPersonId, studentId)
                .last("LIMIT 1"));
        double boost = 0D;
        if (info != null) {
            if (containsIgnoreCase(job.getCity(), info.getWorkCity())) {
                boost += 0.35D;
            }
            if (containsIgnoreCase(job.getJobType(), info.getType())) {
                boost += 0.25D;
            }
            if (containsIgnoreCase(job.getEducation(), info.getEducation())) {
                boost += 0.20D;
            }
            if (keywordHit(info.getWorkPosition(), job.getTitle(), job.getDescription()) > 0) {
                boost += 0.20D;
            }
        }
        return Math.min(1D, boost);
    }

    private Map<Integer, Map<Integer, Double>> buildStudentInteractions() {
        Map<Integer, Map<Integer, Double>> interactions = new HashMap<>();

        jobBehaviorService.list().forEach(behavior -> {
            if (behavior.getStudentId() == null || behavior.getJobId() == null) {
                return;
            }
            interactions.computeIfAbsent(behavior.getStudentId(), key -> new HashMap<>())
                    .merge(behavior.getJobId(), behaviorWeight(behavior.getBehaviorType()), Double::sum);
        });

        resumeDeliveryService.list().forEach(delivery -> {
            if (delivery.getStudentId() == null) {
                return;
            }
            Integer jobId = inferDeliveredJobId(delivery);
            if (jobId == null) {
                return;
            }
            interactions.computeIfAbsent(delivery.getStudentId(), key -> new HashMap<>())
                    .merge(jobId, 3D, Double::sum);
        });

        return interactions;
    }

    private Map<Integer, Double> buildJobNorms(Map<Integer, Map<Integer, Double>> interactions) {
        Map<Integer, Double> norms = new HashMap<>();
        for (Map<Integer, Double> vector : interactions.values()) {
            for (Map.Entry<Integer, Double> entry : vector.entrySet()) {
                norms.merge(entry.getKey(), entry.getValue() * entry.getValue(), Double::sum);
            }
        }
        return norms;
    }

    private Map<Long, Double> buildCoOccurrence(Map<Integer, Map<Integer, Double>> interactions) {
        Map<Long, Double> coOccurrence = new HashMap<>();
        for (Map<Integer, Double> vector : interactions.values()) {
            List<Map.Entry<Integer, Double>> entries = new ArrayList<>(vector.entrySet());
            for (int i = 0; i < entries.size(); i++) {
                for (int j = i + 1; j < entries.size(); j++) {
                    int left = entries.get(i).getKey();
                    int right = entries.get(j).getKey();
                    long key = pairKey(left, right);
                    coOccurrence.merge(key, entries.get(i).getValue() * entries.get(j).getValue(), Double::sum);
                }
            }
        }
        return coOccurrence;
    }

    private Integer inferDeliveredJobId(ResumeDelivery delivery) {
        JobBehavior matched = jobBehaviorService.getOne(new LambdaQueryWrapper<JobBehavior>()
                .eq(JobBehavior::getStudentId, delivery.getStudentId())
                .eq(JobBehavior::getUnitId, delivery.getUnitId())
                .eq(JobBehavior::getBehaviorType, JobBehaviorType.DELIVER)
                .orderByDesc(JobBehavior::getCreatedAt)
                .last("LIMIT 1"));
        return matched == null ? null : matched.getJobId();
    }

    private double similarity(Integer leftJobId, Integer rightJobId, Map<Integer, Double> norms, Map<Long, Double> coOccurrence) {
        if (leftJobId == null || rightJobId == null) {
            return 0D;
        }
        if (leftJobId.equals(rightJobId)) {
            return 1D;
        }
        Double leftNorm = norms.get(leftJobId);
        Double rightNorm = norms.get(rightJobId);
        if (leftNorm == null || rightNorm == null || leftNorm <= 0D || rightNorm <= 0D) {
            return 0D;
        }
        Double co = coOccurrence.get(pairKey(leftJobId, rightJobId));
        if (co == null || co <= 0D) {
            return 0D;
        }
        return co / Math.sqrt(leftNorm * rightNorm);
    }

    private double cosine(Map<String, Double> left, Map<String, Double> right) {
        if (left.isEmpty() || right.isEmpty()) {
            return 0D;
        }
        double dot = 0D;
        double leftNorm = 0D;
        double rightNorm = 0D;
        for (Map.Entry<String, Double> entry : left.entrySet()) {
            double leftValue = entry.getValue();
            leftNorm += leftValue * leftValue;
            dot += leftValue * right.getOrDefault(entry.getKey(), 0D);
        }
        for (double value : right.values()) {
            rightNorm += value * value;
        }
        if (leftNorm <= 0D || rightNorm <= 0D) {
            return 0D;
        }
        return dot / Math.sqrt(leftNorm * rightNorm);
    }

    private Map<String, Double> tokenize(String text) {
        Map<String, Double> tokens = new HashMap<>();
        if (!StringUtils.hasText(text)) {
            return tokens;
        }
        for (String token : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{Nd}]+")) {
            if (!StringUtils.hasText(token) || token.length() <= 1) {
                continue;
            }
            tokens.merge(token.trim(), 1D, Double::sum);
        }
        return tokens;
    }

    private void appendText(StringBuilder sb, String text) {
        if (StringUtils.hasText(text)) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(text.trim());
        }
    }

    private boolean containsIgnoreCase(String source, String keyword) {
        return StringUtils.hasText(source) && StringUtils.hasText(keyword)
                && source.toLowerCase(Locale.ROOT).contains(keyword.trim().toLowerCase(Locale.ROOT));
    }

    private int keywordHit(String keywords, String textA, String textB) {
        if (!StringUtils.hasText(keywords)) {
            return 0;
        }
        String merged = ((textA == null ? "" : textA) + " " + (textB == null ? "" : textB)).toLowerCase(Locale.ROOT);
        int hit = 0;
        for (String token : keywords.toLowerCase(Locale.ROOT).split("[,，、;；/\\s]+")) {
            if (!StringUtils.hasText(token)) {
                continue;
            }
            if (merged.contains(token.trim())) {
                hit++;
            }
        }
        return hit;
    }

    private int behaviorBonus(Integer studentId, Integer jobId, String behaviorType, int cap) {
        long count = jobBehaviorService.count(new LambdaQueryWrapper<JobBehavior>()
                .eq(JobBehavior::getStudentId, studentId)
                .eq(JobBehavior::getJobId, jobId)
                .eq(JobBehavior::getBehaviorType, behaviorType));
        if (count <= 0) {
            return 0;
        }
        return Math.min(cap, (int) count);
    }

    private double behaviorWeight(String behaviorType) {
        if (behaviorType == null) {
            return 0.5D;
        }
        return switch (behaviorType.toUpperCase(Locale.ROOT)) {
            case JobBehaviorType.DELIVER -> 3D;
            case JobBehaviorType.CLICK -> 1.5D;
            case JobBehaviorType.EXPOSURE -> 0.5D;
            default -> 0.5D;
        };
    }

    private long pairKey(int left, int right) {
        int min = Math.min(left, right);
        int max = Math.max(left, right);
        return (((long) min) << 32) | (max & 0xffffffffL);
    }

    private int toPercent(Double value) {
        if (value == null) {
            return 0;
        }
        return (int) Math.max(0, Math.min(100, Math.round(value)));
    }

    private double round2(double value) {
        return Math.round(value * 100D) / 100D;
    }
}
