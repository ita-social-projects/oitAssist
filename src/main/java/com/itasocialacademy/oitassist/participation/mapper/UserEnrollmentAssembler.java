package com.itasocialacademy.oitassist.participation.mapper;

import com.itasocialacademy.oitassist.participation.dao.dto.response.ApplicationListItemResponse;
import com.itasocialacademy.oitassist.participation.dao.dto.response.ParticipationListItemResponse;
import com.itasocialacademy.oitassist.participation.dao.dto.response.StudentAcademicSummary;
import com.itasocialacademy.oitassist.participation.dao.dto.response.UserSummary;
import com.itasocialacademy.oitassist.participation.dao.model.Application;
import com.itasocialacademy.oitassist.participation.dao.model.Participation;
import com.itasocialacademy.oitassist.participation.mapper.interfaces.UserSummaryMapper;
import com.itasocialacademy.oitassist.school.api.dto.SchoolDetail;
import com.itasocialacademy.oitassist.school.api.interfaces.SchoolFacade;
import com.itasocialacademy.oitassist.user.api.dto.StudentProfileDetails;
import com.itasocialacademy.oitassist.user.api.dto.UserProfileDetails;
import com.itasocialacademy.oitassist.user.api.interfaces.UserFacade;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserEnrollmentAssembler {
    private final UserFacade userFacade;
    private final SchoolFacade schoolFacade;
    private final UserSummaryMapper userSummaryMapper;

    public <T, R> List<R> enrichWithUser(
        List<T> items,
        Function<T, Long> userIdExtractor,
        BiFunction<T, UserProfileDetails, R> combiner) {
        List<Long> userIds = items.stream()
            .map(userIdExtractor)
            .distinct()
            .toList();

        Map<Long, UserProfileDetails> usersById = userFacade.findProfilesByIds(userIds).stream()
            .collect(Collectors.toMap(UserProfileDetails::id, Function.identity()));

        return items.stream()
            .map(item -> combiner.apply(item, usersById.get(userIdExtractor.apply(item))))
            .toList();
    }

    public List<ApplicationListItemResponse> toApplicationResponses(List<Application> applications) {
        if (applications == null || applications.isEmpty()) {
            return List.of();
        }
        StudentBatchContext context = loadStudentBatchContext(
            applications.stream().map(Application::getUserId).toList());

        return applications.stream()
            .map(app -> new ApplicationListItemResponse(
                app.getId(),
                app.getIssuedAt(),
                app.getStatus(),
                context.userOf(app.getUserId()),
                context.academicOf(app.getUserId())))
            .toList();
    }

    public List<ParticipationListItemResponse> toParticipationResponses(List<Participation> participations) {
        if (participations == null || participations.isEmpty()) {
            return List.of();
        }
        StudentBatchContext context = loadStudentBatchContext(
            participations.stream().map(Participation::getUserId).toList());

        return participations.stream()
            .map(participation -> new ParticipationListItemResponse(
                participation.getId(),
                participation.getUserId(),
                context.userOf(participation.getUserId()),
                context.academicOf(participation.getUserId())))
            .toList();
    }

    private StudentBatchContext loadStudentBatchContext(List<Long> rawUserIds) {
        List<Long> userIds = rawUserIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        return new StudentBatchContext(
            loadUserSummaries(userIds),
            loadStudentAcademicSummaries(userIds));
    }

    private record StudentBatchContext(
        Map<Long, UserSummary> usersById,
        Map<Long, StudentAcademicSummary> academicByUserId) {
        UserSummary userOf(Long userId) {
            return userId == null ? null : usersById.get(userId);
        }

        StudentAcademicSummary academicOf(Long userId) {
            return userId == null ? null : academicByUserId.get(userId);
        }
    }

    private Map<Long, UserSummary> loadUserSummaries(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userFacade.findProfilesByIds(userIds).stream()
            .collect(Collectors.toMap(
                UserProfileDetails::id,
                userSummaryMapper::toUserSummary,
                (first, second) -> first));
    }

    private Map<Long, StudentAcademicSummary> loadStudentAcademicSummaries(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        List<StudentProfileDetails> profiles = userFacade.findStudentProfilesByUserIds(userIds);
        if (profiles.isEmpty()) {
            return Map.of();
        }

        List<Long> schoolIds = profiles.stream()
            .map(StudentProfileDetails::schoolId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();

        Map<Long, SchoolDetail> schoolsById = schoolIds.isEmpty()
            ? Map.of()
            : schoolFacade.findSchoolsByIds(schoolIds).stream()
                .collect(Collectors.toMap(SchoolDetail::id, Function.identity(), (first, second) -> first));

        return profiles.stream()
            .collect(Collectors.toMap(
                StudentProfileDetails::userId,
                profile -> userSummaryMapper.toStudentAcademicSummary(
                    profile,
                    profile.schoolId() == null ? null : schoolsById.get(profile.schoolId())),
                (first, second) -> first));
    }
}
