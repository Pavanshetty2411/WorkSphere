package com.example.WorkSphere.controllers;

import com.example.WorkSphere.model.Email;
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.services.EmailClusterServices;
import com.example.WorkSphere.services.UserSerives;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/email-clusters") // The new base path for all cluster-related actions
public class EmailClusterController {

    @Autowired
    private EmailClusterServices emailClusterService;
    @Autowired
    private UserSerives userService;

    private User getAuthenticatedUser(OAuth2User oauth2User) {
        return userService.processOAuthPostLogin(oauth2User);
    }

    /**
     * GET /api/email-clusters
     * Gets a list of all unique cluster names for the user.
     */
    @GetMapping
    public List<String> getEmailClusters(@AuthenticationPrincipal OAuth2User oauth2User) {
        User user = getAuthenticatedUser(oauth2User);
        return emailClusterService.getClusterNamesForUser(user);
    }

    /**
     * GET /api/email-clusters/{clusterName}/emails
     * Gets a paginated list of all emails belonging to a specific cluster.
     */
    @GetMapping("/{clusterName}/emails")
    public Page<Email> getEmailsByCluster(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @PathVariable String clusterName,
            Pageable pageable) {
        User user = getAuthenticatedUser(oauth2User);
        return emailClusterService.getEmailsByClusterName(user, clusterName, pageable);
    }

    /**
     * GET /api/email-clusters/stats
     * Gets a count of emails per cluster for a dashboard view.
     */
    @GetMapping("/stats")
    public Map<String, Long> getClusterStats(@AuthenticationPrincipal OAuth2User oauth2User) {
        User user = getAuthenticatedUser(oauth2User);
        return emailClusterService.getClusterStats(user);
    }
}