package io.jenkins.plugins.credentials.secretsmanager.util;

import software.amazon.awssdk.services.secretsmanager.model.Tag;
import io.jenkins.plugins.credentials.secretsmanager.factory.Tags;

/**
 * Tags that the Jenkins plugin looks for.
 */
public abstract class AwsTags {
    private AwsTags() {

    }

    public static Tag apiuri(String apiUri) {
        return AwsTags.tag(Tags.apiuri, apiUri);
    }

    public static Tag appid(String appId) {
        return AwsTags.tag(Tags.appid, appId);
    }

    public static Tag filename(String filename) {
        return AwsTags.tag(Tags.filename, filename);
    }

    public static Tag folder(String folder) {
        return AwsTags.tag(Tags.folder, folder);
    }

    public static Tag scope(String scope) {
        return AwsTags.tag(Tags.scope, scope);
    }

    public static Tag username(String username) {
        return AwsTags.tag(Tags.username, username);
    }

    public static Tag type(String type) {
        return tag(Tags.type, type);
    }

    public static Tag tag(String key) {
        return Tag.builder().key(key).build();
    }

    public static Tag tag(String key, String value) {
        return Tag.builder().key(key).value(value).build();
    }
}
