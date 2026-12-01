/*
 * Copyright 2013-2016 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package consulo.unity3d.importing;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.concurrent.coroutine.ReadLock;
import consulo.content.bundle.Sdk;
import consulo.localize.LocalizeValue;
import consulo.module.ModifiableModuleModel;
import consulo.module.Module;
import consulo.module.creation.importing.ModuleImportProvider;
import consulo.project.Project;
import consulo.project.ProjectRunOneService;
import consulo.project.startup.StartupManager;
import consulo.ui.ex.wizard.WizardStep;
import consulo.ui.image.Image;
import consulo.unity3d.icon.Unity3dIconGroup;
import consulo.unity3d.base.jsonApi.UnityOpenFilePostHandlerRequest;
import consulo.unity3d.localize.Unity3dLocalize;
import consulo.unity3d.importing.ui.Unity3dWizardStep;
import consulo.util.concurrent.coroutine.Coroutine;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import jakarta.inject.Inject;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * @author VISTALL
 * @since 29.12.14
 */
@ExtensionImpl
public class Unity3dModuleImportProvider implements ModuleImportProvider<UnityModuleImportContext> {
    @Nullable
    private Sdk myPredefinedSdk;
    @Nullable
    private UnityOpenFilePostHandlerRequest myRequest;

    @Inject
    public Unity3dModuleImportProvider() {
    }

    public Unity3dModuleImportProvider(@Nonnull Sdk predefinedSdk, @Nonnull UnityOpenFilePostHandlerRequest request) {
        myPredefinedSdk = predefinedSdk;
        myRequest = request;
    }

    @Nonnull
    @Override
    public UnityModuleImportContext createContext(@Nullable Project project) {
        UnityModuleImportContext context = new UnityModuleImportContext(project);
        context.setSdk(myPredefinedSdk);
        context.setRequestor(myRequest);
        return context;
    }

    @Override
    public String getId() {
        return "unity3d";
    }

    @Nonnull
    @Override
    public LocalizeValue getName() {
        return Unity3dLocalize.unityName();
    }

    @Nonnull
    @Override
    public Image getIcon() {
        return Unity3dIconGroup.unity3d();
    }

    @Override
    public boolean canImport(@Nonnull Path fileOrDirectory) {
        return Files.isDirectory(fileOrDirectory)
            && Files.exists(fileOrDirectory.resolve("ProjectSettings/ProjectSettings.asset"));
    }

    @Override
    public Coroutine<Object, Object> process(@Nonnull UnityModuleImportContext context, @Nonnull Project project, @Nonnull ModifiableModuleModel model, @Nonnull Consumer<Module> newModuleConsumer) {
        return ReadLock.apply(i -> {
            Sdk unitySdk = context.getSdk();

            UnityOpenFilePostHandlerRequest requestor = context.getRequestor();

            Module rootModule = model.newModule(project.getName(), project.getBasePath());

            newModuleConsumer.accept(rootModule);

            project.getInstance(ProjectRunOneService.class).register(UnityRunOneExtension.ID, new UnityRunOneExtension.Data(unitySdk == null ? null : unitySdk.getName(), requestor));
            return null;
        }).toCoroutine();
     }

    @Override
    public void buildSteps(@Nonnull Consumer<WizardStep<UnityModuleImportContext>> consumer, @Nonnull UnityModuleImportContext context) {
        consumer.accept(new Unity3dWizardStep(context));
    }
}
