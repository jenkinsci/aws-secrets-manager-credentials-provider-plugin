package io.jenkins.plugins.credentials.secretsmanager.factory;

/**
 * The tags on the Secrets Manager entry that we use.
 */
public abstract class Tags {
    private static final String namespace = "jenkins:credentials:";

    public static final String filename = namespace + "filename";
    public static final String folder = namespace + "folder";
    public static final String scope = namespace + "scope";
    public static final String type = namespace + "type";
    public static final String username = namespace + "username";
    public static final String apiuri = namespace + "apiuri";
    public static final String appid = namespace + "appid";

    private Tags() {

    }
}
