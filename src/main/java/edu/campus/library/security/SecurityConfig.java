package edu.campus.library.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.authentication.mechanism.http.BasicAuthenticationMechanismDefinition;
import jakarta.security.enterprise.identitystore.InMemoryIdentityStoreDefinition;

@ApplicationScoped
@BasicAuthenticationMechanismDefinition(realmName = "library")
@InMemoryIdentityStoreDefinition({
        @InMemoryIdentityStoreDefinition.Credentials(
                callerName = "librarian", password = "change-me", groups = {"STAFF"}),
        @InMemoryIdentityStoreDefinition.Credentials(
                callerName = "student", password = "change-me", groups = {"MEMBER"})
})
public class SecurityConfig {
}
