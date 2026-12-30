package io.jenkins.plugins.credentials.secretsmanager;

import com.cloudbees.hudson.plugins.folder.Folder;
import com.cloudbees.plugins.credentials.CredentialsProvider;
import com.cloudbees.plugins.credentials.CredentialsScope;
import com.cloudbees.plugins.credentials.common.StandardCredentials;
import hudson.model.FreeStyleProject;
import hudson.model.Item;
import hudson.model.ItemGroup;
import hudson.model.Result;
import hudson.security.ACL;
import io.jenkins.plugins.casc.misc.ConfiguredWithCode;
import io.jenkins.plugins.credentials.secretsmanager.factory.Type;
import io.jenkins.plugins.credentials.secretsmanager.util.*;
import io.jenkins.plugins.credentials.secretsmanager.util.assertions.CustomAssertions;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.secretsmanager.model.Tag;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Only Jenkins itself should be able to use credentials with the System scope.
 */
public class SystemScopeIT {

    public final MyJenkinsConfiguredWithCodeRule jenkins = new MyJenkinsConfiguredWithCodeRule();
    public final AWSSecretsManagerRule secretsManager = new AWSSecretsManagerRule();

    @Rule
    public final TestRule chain = Rules.jenkinsWithSecretsManager(jenkins, secretsManager);

    @Test
    @ConfiguredWithCode(value = "/integration.yml")
    public void shouldOnlyBeAccessibleFromJenkins() throws IOException {
        final var untagged = createSecret(AwsTags.type(Type.string));
        final var global = createSecret(AwsTags.type(Type.string), AwsTags.scope("global"));
        final var system = createSecret(AwsTags.type(Type.string), AwsTags.scope("system"));

        final var folder = jenkins.jenkins.createProject(Folder.class, "folder");
        final var jobInFolder = folder.createProject(FreeStyleProject.class, "job");
        final var topLevelJob = jenkins.jenkins.createProject(FreeStyleProject.class, "job");

        assertThat(idsInGroup(jenkins.jenkins)).containsExactlyInAnyOrder(untagged, global, system);
        assertThat(idsInGroup(folder)).containsExactlyInAnyOrder(untagged, global);
        assertThat(idsInItem(jobInFolder)).containsExactlyInAnyOrder(untagged, global);
        assertThat(idsInItem(topLevelJob)).containsExactlyInAnyOrder(untagged, global);
    }

    @Test
    @ConfiguredWithCode(value = "/integration.yml")
    public void shouldNotBindInTopLevelPipeline() {
        final var system = createSecret(AwsTags.type(Type.string), AwsTags.scope("system"));

        final var run = jenkins.getPipelines().run(
                "node { withCredentials([string(credentialsId: '" + system + "', variable: 'VAR')]) { echo 'bound' } }");

        CustomAssertions.assertThat(run)
                .hasResult(Result.FAILURE)
                .hasLogContaining("Could not find credentials entry with ID '" + system + "'");
    }

    @Test
    @ConfiguredWithCode(value = "/integration.yml")
    public void shouldIgnoreSecretWithUnknownScope() {
        createSecret(AwsTags.type(Type.string), AwsTags.scope("sytem"));
        final var valid = createSecret(AwsTags.type(Type.string));

        assertThat(idsInGroup(jenkins.jenkins)).containsExactly(valid);
    }

    @Test
    @ConfiguredWithCode(value = "/integration.yml")
    public void shouldSetScopeOnEveryTypeAndSnapshot() {
        final var types = List.of(Type.string, Type.usernamePassword, Type.sshUserPrivateKey, Type.certificate,
                Type.file, Type.githubApp);
        types.forEach(type -> createSecret(AwsTags.type(type), AwsTags.scope("system")));

        final var credentials = jenkins.getCredentials().lookup(StandardCredentials.class);

        assertThat(credentials).hasSameSizeAs(types);
        assertThat(credentials).allSatisfy(credential -> {
            assertThat(credential.getScope()).isEqualTo(CredentialsScope.SYSTEM);
            assertThat(CredentialSnapshots.snapshot(credential).getScope()).isEqualTo(CredentialsScope.SYSTEM);
        });
    }

    private static List<String> idsInGroup(ItemGroup<?> group) {
        return ids(CredentialsProvider.lookupCredentialsInItemGroup(StandardCredentials.class, group, ACL.SYSTEM2, List.of()));
    }

    private static List<String> idsInItem(Item item) {
        return ids(CredentialsProvider.lookupCredentialsInItem(StandardCredentials.class, item, ACL.SYSTEM2, List.of()));
    }

    private static List<String> ids(List<StandardCredentials> credentials) {
        return credentials.stream().map(StandardCredentials::getId).toList();
    }

    private String createSecret(Tag... tags) {
        final var binary = List.of(tags).stream().anyMatch(tag -> List.of(Type.certificate, Type.file).contains(tag.value()));
        return secretsManager.getClient().createSecret(secret -> {
            secret.name(CredentialNames.random());
            if (binary) {
                secret.secretBinary(SdkBytes.fromUtf8String("supersecret"));
            } else {
                secret.secretString("supersecret");
            }
            secret.tags(tags);
        }).name();
    }
}
