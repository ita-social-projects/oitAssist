@ApplicationModule(
    displayName = "Participation Manager",
    allowedDependencies = {"security::SecurityFacade", "core", "competition::api", "competition::dto",
        "competition::exceptions", "competition::enums", "competition::spi", "user::UserFacade",
        "user::UserAuthDetails", "user::Role", "user::UserProfileDetails", "user::UserNotFoundException",
        "user::ActiveParticipationChecker", "user::StudentProfileDetails", "school::dto", "school::SchoolFacade"})
package com.itasocialacademy.oitassist.participation;

import org.springframework.modulith.ApplicationModule;