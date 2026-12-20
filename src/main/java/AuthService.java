import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class AuthService {

    public enum Role {
        USER,
        ADMIN
    }

    public static final class UserAccount {
        private final String userId;
        private final String emailOrUsername;
        private final String passwordHash;
        private final Role role;

        public UserAccount(String userId, String emailOrUsername, String passwordHash, Role role) {
            this.userId = Objects.requireNonNull(userId);
            this.emailOrUsername = Objects.requireNonNull(emailOrUsername).toLowerCase();
            this.passwordHash = Objects.requireNonNull(passwordHash);
            this.role = Objects.requireNonNull(role);
        }

        public String getUserId() { return userId; }
        public String getEmailOrUsername() { return emailOrUsername; }
        public String getPasswordHash() { return passwordHash; }
        public Role getRole() { return role; }
    }

    public static final class Session {
        private final String token;
        private final String userId;
        private final Role role;

        public Session(String token, String userId, Role role) {
            this.token = token;
            this.userId = userId;
            this.role = role;
        }

        public String getToken() { return token; }
        public String getUserId() { return userId; }
        public Role getRole() { return role; }
    }

    public static final class AuthException extends RuntimeException {
        private final int statusCode;

        public AuthException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }

        public int getStatusCode() { return statusCode; }
    }

    private static final Set<String> PROTECTED_FINANCE_ROUTES = Set.of(
        "GET /transactions",
        "POST /transactions",
        "GET /summaries",
        "GET /exports"
    );

    private final Map<String, UserAccount> accountsByLogin = new ConcurrentHashMap<>();
    private final Map<String, Session> activeSessions = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    public void registerUser(String userId, String emailOrUsername, String rawPassword, Role role) {
        String key = emailOrUsername.trim().toLowerCase();
        String hash = hashPassword(rawPassword);
        accountsByLogin.put(key, new UserAccount(userId, key, hash, role));
    }

    public String login(String emailOrUsername, String rawPassword) {
        if (emailOrUsername == null || rawPassword == null) {
            throw new AuthException(401, "Invalid credentials");
        }

        String key = emailOrUsername.trim().toLowerCase();
        UserAccount account = accountsByLogin.get(key);
        String candidateHash = hashPassword(rawPassword);

        // Constant-time comparison and identical 401 response to avoid user enumeration
        boolean userExists = account != null;
        boolean passwordMatches = userExists && MessageDigest.isEqual(
            account.getPasswordHash().getBytes(StandardCharsets.UTF_8),
            candidateHash.getBytes(StandardCharsets.UTF_8)
        );

        if (!userExists || !passwordMatches) {
            throw new AuthException(401, "Invalid credentials");
        }

        byte[] randomBytes = new byte[24];
        secureRandom.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        activeSessions.put(token, new Session(token, account.getUserId(), account.getRole()));
        return token;
    }

    public Session authenticate(String token) {
        if (token == null || token.isBlank()) {
            throw new AuthException(401, "Authentication required");
        }
        Session session = activeSessions.get(token);
        if (session == null) {
            throw new AuthException(401, "Invalid or expired session");
        }
        return session;
    }

    public Session authorizeFinanceRoute(String token, String route, String resourceOwnerId) {
        Session session = authenticate(token);

        String normalizedRoute = route == null ? "" : route.trim().toUpperCase();
        if (!PROTECTED_FINANCE_ROUTES.contains(normalizedRoute)) {
            throw new AuthException(403, "Route is not permitted");
        }

        boolean isAdmin = session.getRole() == Role.ADMIN;
        boolean isOwner = resourceOwnerId != null && resourceOwnerId.equals(session.getUserId());

        if (!isAdmin && !isOwner) {
            throw new AuthException(403, "Forbidden: insufficient role or ownership");
        }

        return session;
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            activeSessions.remove(token);
        }
    }

    private static String hashPassword(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(encoded.length * 2);
            for (byte b : encoded) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
