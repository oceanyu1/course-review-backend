package com.oceancode.coursereview.services;

import com.oceancode.coursereview.domain.entities.User;

public interface AccountService {
    /** Returns false if too many emails were sent to this address recently. */
    boolean sendVerificationEmail(User user);
    void verifyEmail(String token);
    void requestPasswordReset(String email);
    void resetPassword(String token, String newPassword);
}
