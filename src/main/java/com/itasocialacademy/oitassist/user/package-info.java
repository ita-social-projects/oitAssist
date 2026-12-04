@ApplicationModule(
    displayName = "User",
    allowedDependencies = {"core", "security::UserDetailsImpl", "security::SecurityUserProvider",
        "security::SecurityFacade", "security::OAuthUserProvisioningPort", "security::SecurityFacade",
        "competition :: enums", "participation :: api", "school::SchoolFacade", "school::dto"})
package com.itasocialacademy.oitassist.user;

import org.springframework.modulith.ApplicationModule;