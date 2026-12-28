tion.EventFiringTaskExecuter.execute(EventFiringTaskExecuter.java:52)
2026-12-28T09:18:55.4536149Z 	at org.gradle.execution.plan.LocalTaskNodeExecutor.execute(LocalTaskNodeExecutor.java:42)
2026-12-28T09:18:55.4537873Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$InvokeNodeExecutorsAction.execute(DefaultTaskExecutionGraph.java:331)
2026-12-28T09:18:55.4539652Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$InvokeNodeExecutorsAction.execute(DefaultTaskExecutionGraph.java:318)
2026-12-28T09:18:55.4541597Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$BuildOperationAwareExecutionAction.lambda$execute$0(DefaultTaskExecutionGraph.java:314)
2026-12-28T09:18:55.4543650Z 	at org.gradle.internal.operations.CurrentBuildOperationRef.with(CurrentBuildOperationRef.java:85)
2026-12-28T09:18:55.4545302Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$BuildOperationAwareExecutionAction.execute(DefaultTaskExecutionGraph.java:314)
2026-12-28T09:18:55.4547085Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$BuildOperationAwareExecutionAction.execute(DefaultTaskExecutionGraph.java:303)
2026-12-28T09:18:55.4548723Z 	at org.gradle.execution.plan.DefaultPlanExecutor$ExecutorWorker.execute(DefaultPlanExecutor.java:459)
2026-12-28T09:18:55.4549939Z 	at org.gradle.execution.plan.DefaultPlanExecutor$ExecutorWorker.run(DefaultPlanExecutor.java:376)
2026-12-28T09:18:55.4551614Z 	at org.gradle.internal.concurrent.ExecutorPolicy$CatchAndRecordFailures.onExecute(ExecutorPolicy.java:64)
2026-12-28T09:18:55.4553166Z 	at org.gradle.internal.concurrent.AbstractManagedExecutor$1.run(AbstractManagedExecutor.java:48)
2026-12-28T09:18:55.4554816Z Caused by: org.gradle.api.internal.tasks.compile.CompilationFailedException: Compilation failed; see the compiler output below.
2026-12-28T09:18:55.4556176Z Note: Recompile with -Xlint:deprecation for details.
2026-12-28T09:18:55.4557061Z Note: Some input files use or override a deprecated API.
2026-12-28T09:18:55.4558398Z /home/runner/work/alvyron-tools/alvyron-tools/app/src/main/java/com/alvyron/tools/BuildActivity.java:229: error: cannot find symbol
2026-12-28T09:18:55.4559496Z         bridge.close();
2026-12-28T09:18:55.4560133Z               ^
2026-12-28T09:18:55.4560734Z   symbol:   method close()
2026-12-28T09:18:55.4561436Z   location: variable bridge of type BuildBridge
2026-12-28T09:18:55.4563190Z /home/runner/work/alvyron-tools/alvyron-tools/app/src/main/java/com/alvyron/tools/BuildActivity.java:45: error: constructor BuildBridge in class BuildBridge cannot be applied to given types;
2026-12-28T09:18:55.4564549Z         bridge = new BuildBridge(this);
2026-12-28T09:18:55.4565198Z                  ^
2026-12-28T09:18:55.4565757Z   required: Activity,WebView
2026-12-28T09:18:55.4566356Z   found:    BuildActivity
2026-12-28T09:18:55.4567112Z   reason: actual and formal argument lists differ in length
2026-12-28T09:18:55.4568358Z /home/runner/work/alvyron-tools/alvyron-tools/app/src/main/java/com/alvyron/tools/BuildActivity.java:46: error: cannot find symbol
2026-12-28T09:18:55.4569476Z         bridge.listener = event -> {
2026-12-28T09:18:55.4570073Z               ^
2026-12-28T09:18:55.4574018Z   symbol:   variable listener
2026-12-28T09:18:55.4574844Z   location: variable bridge of type BuildBridge
2026-12-28T09:18:55.4576280Z /home/runner/work/alvyron-tools/alvyron-tools/app/src/main/java/com/alvyron/tools/BuildActivity.java:46: error: lambda expression not expected here
2026-12-28T09:18:55.4577529Z         bridge.listener = event -> {
2026-12-28T09:18:55.4578248Z                           ^
2026-12-28T09:18:55.4578837Z 4 errors
2026-12-28T09:18:55.4579781Z 	at org.gradle.api.internal.tasks.compile.JdkJavaCompiler.execute(JdkJavaCompiler.java:84)
2026-12-28T09:18:55.4581101Z 	at org.gradle.api.internal.tasks.compile.JdkJavaCompiler.execute(JdkJavaCompiler.java:46)
2026-12-28T09:18:55.4582652Z 	at org.gradle.api.internal.tasks.compile.NormalizingJavaCompiler.delegateAndHandleErrors(NormalizingJavaCompiler.java:98)
2026-12-28T09:18:55.4584315Z 	at org.gradle.api.internal.tasks.compile.NormalizingJavaCompiler.execute(NormalizingJavaCompiler.java:52)
2026-12-28T09:18:55.4585813Z 	at org.gradle.api.internal.tasks.compile.NormalizingJavaCompiler.execute(NormalizingJavaCompiler.java:38)
2026-12-28T09:18:55.4587553Z 	at org.gradle.api.internal.tasks.compile.AnnotationProcessorDiscoveringCompiler.execute(AnnotationProcessorDiscoveringCompiler.java:52)
2026-12-28T09:18:55.4589562Z 	at org.gradle.api.internal.tasks.compile.AnnotationProcessorDiscoveringCompiler.execute(AnnotationProcessorDiscoveringCompiler.java:38)
2026-12-28T09:18:55.4591686Z 	at org.gradle.api.internal.tasks.compile.ModuleApplicationNameWritingCompiler.execute(ModuleApplicationNameWritingCompiler.java:46)
2026-12-28T09:18:55.4593825Z 	at org.gradle.api.internal.tasks.compile.ModuleApplicationNameWritingCompiler.execute(ModuleApplicationNameWritingCompiler.java:36)
2026-12-28T09:18:55.4595581Z 	at org.gradle.jvm.toolchain.internal.DefaultToolchainJavaCompiler.execute(DefaultToolchainJavaCompiler.java:57)
2026-12-28T09:18:55.4597171Z 	at org.gradle.api.tasks.compile.JavaCompile.lambda$createToolchainCompiler$3(JavaCompile.java:205)
2026-12-28T09:18:55.4598600Z 	at org.gradle.api.internal.tasks.compile.CleaningJavaCompiler.execute(CleaningJavaCompiler.java:53)
2026-12-28T09:18:55.4600503Z 	at org.gradle.api.internal.tasks.compile.incremental.IncrementalCompilerFactory.lambda$createRebuildAllCompiler$0(IncrementalCompilerFactory.java:52)
2026-12-28T09:18:55.4608162Z 	at org.gradle.api.internal.tasks.compile.incremental.SelectiveCompiler.execute(SelectiveCompiler.java:70)
2026-12-28T09:18:55.4609884Z 	at org.gradle.api.internal.tasks.compile.incremental.SelectiveCompiler.execute(SelectiveCompiler.java:44)
2026-12-28T09:18:55.4611688Z 	at org.gradle.api.internal.tasks.compile.incremental.IncrementalResultStoringCompiler.execute(IncrementalResultStoringCompiler.java:66)
2026-12-28T09:18:55.4613971Z 	at org.gradle.api.internal.tasks.compile.incremental.IncrementalResultStoringCompiler.execute(IncrementalResultStoringCompiler.java:52)
2026-12-28T09:18:55.4615840Z 	at org.gradle.api.internal.tasks.compile.CompileJavaBuildOperationReportingCompiler$1.call(CompileJavaBuildOperationReportingCompiler.java:64)
2026-12-28T09:18:55.4618155Z 	at org.gradle.api.internal.tasks.compile.CompileJavaBuildOperationReportingCompiler$1.call(CompileJavaBuildOperationReportingCompiler.java:48)
2026-12-28T09:18:55.4620124Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:209)
2026-12-28T09:18:55.4664206Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:204)
2026-12-28T09:18:55.4684702Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:66)
2026-12-28T09:18:55.4710023Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.4757855Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:166)
2026-12-28T09:18:55.4794075Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.4808564Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.call(DefaultBuildOperationRunner.java:53)
2026-12-28T09:18:55.4841663Z 	at org.gradle.api.internal.tasks.compile.CompileJavaBuildOperationReportingCompiler.execute(CompileJavaBuildOperationReportingCompiler.java:48)
2026-12-28T09:18:55.4877336Z 	at org.gradle.api.tasks.compile.JavaCompile.performCompilation(JavaCompile.java:223)
2026-12-28T09:18:55.4911491Z 	at org.gradle.api.tasks.compile.JavaCompile.performIncrementalCompilation(JavaCompile.java:164)
2026-12-28T09:18:55.4934135Z 	at org.gradle.api.tasks.compile.JavaCompile.compile(JavaCompile.java:149)
2026-12-28T09:18:55.4978618Z 	at java.base/jdk.internal.reflect.NativeMethodAccessorImpl.invoke0(Native Method)
2026-12-28T09:18:55.5014064Z 	at java.base/jdk.internal.reflect.NativeMethodAccessorImpl.invoke(NativeMethodAccessorImpl.java:77)
2026-12-28T09:18:55.5034123Z 	at java.base/jdk.internal.reflect.DelegatingMethodAccessorImpl.invoke(DelegatingMethodAccessorImpl.java:43)
2026-12-28T09:18:55.5093429Z 	at org.gradle.internal.reflect.JavaMethod.invoke(JavaMethod.java:125)
2026-12-28T09:18:55.5113942Z 	at org.gradle.api.internal.project.taskfactory.IncrementalTaskAction.doExecute(IncrementalTaskAction.java:45)
2026-12-28T09:18:55.5154049Z 	at org.gradle.api.internal.project.taskfactory.StandardTaskAction.execute(StandardTaskAction.java:51)
2026-12-28T09:18:55.5183521Z 	at org.gradle.api.internal.project.taskfactory.IncrementalTaskAction.execute(IncrementalTaskAction.java:26)
2026-12-28T09:18:55.5214047Z 	at org.gradle.api.internal.project.taskfactory.StandardTaskAction.execute(StandardTaskAction.java:29)
2026-12-28T09:18:55.5233924Z 	at org.gradle.api.internal.tasks.execution.TaskExecution$3.run(TaskExecution.java:244)
2026-12-28T09:18:55.5361890Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$1.execute(DefaultBuildOperationRunner.java:29)
2026-12-28T09:18:55.5364714Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$1.execute(DefaultBuildOperationRunner.java:26)
2026-12-28T09:18:55.5366642Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:66)
2026-12-28T09:18:55.5369278Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.5370322Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:166)
2026-12-28T09:18:55.5371290Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.5372250Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.run(DefaultBuildOperationRunner.java:47)
2026-12-28T09:18:55.5373310Z 	at org.gradle.api.internal.tasks.execution.TaskExecution.executeAction(TaskExecution.java:229)
2026-12-28T09:18:55.5374185Z 	at org.gradle.api.internal.tasks.execution.TaskExecution.executeActions(TaskExecution.java:212)
2026-12-28T09:18:55.5375116Z 	at org.gradle.api.internal.tasks.execution.TaskExecution.executeWithPreviousOutputFiles(TaskExecution.java:195)
2026-12-28T09:18:55.5375989Z 	at org.gradle.api.internal.tasks.execution.TaskExecution.execute(TaskExecution.java:162)
2026-12-28T09:18:55.5376757Z 	at org.gradle.internal.execution.steps.ExecuteStep.executeInternal(ExecuteStep.java:105)
2026-12-28T09:18:55.5377882Z 	at org.gradle.internal.execution.steps.ExecuteStep.access$000(ExecuteStep.java:44)
2026-12-28T09:18:55.5378910Z 	at org.gradle.internal.execution.steps.ExecuteStep$1.call(ExecuteStep.java:59)
2026-12-28T09:18:55.5380002Z 	at org.gradle.internal.execution.steps.ExecuteStep$1.call(ExecuteStep.java:56)
2026-12-28T09:18:55.5381673Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:209)
2026-12-28T09:18:55.5383912Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:204)
2026-12-28T09:18:55.5385704Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:66)
2026-12-28T09:18:55.5387530Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.5389033Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:166)
2026-12-28T09:18:55.5390737Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.5392266Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.call(DefaultBuildOperationRunner.java:53)
2026-12-28T09:18:55.5394122Z 	at org.gradle.internal.execution.steps.ExecuteStep.execute(ExecuteStep.java:56)
2026-12-28T09:18:55.5395475Z 	at org.gradle.internal.execution.steps.ExecuteStep.execute(ExecuteStep.java:44)
2026-12-28T09:18:55.5397056Z 	at org.gradle.internal.execution.steps.CancelExecutionStep.execute(CancelExecutionStep.java:42)
2026-12-28T09:18:55.5398517Z 	at org.gradle.internal.execution.steps.TimeoutStep.executeWithoutTimeout(TimeoutStep.java:75)
2026-12-28T09:18:55.5400202Z 	at org.gradle.internal.execution.steps.TimeoutStep.execute(TimeoutStep.java:55)
2026-12-28T09:18:55.5401760Z 	at org.gradle.internal.execution.steps.PreCreateOutputParentsStep.execute(PreCreateOutputParentsStep.java:50)
2026-12-28T09:18:55.5404290Z 	at org.gradle.internal.execution.steps.PreCreateOutputParentsStep.execute(PreCreateOutputParentsStep.java:28)
2026-12-28T09:18:55.5407338Z 	at org.gradle.internal.execution.steps.RemovePreviousOutputsStep.execute(RemovePreviousOutputsStep.java:67)
2026-12-28T09:18:55.5408815Z 	at org.gradle.internal.execution.steps.RemovePreviousOutputsStep.execute(RemovePreviousOutputsStep.java:37)
2026-12-28T09:18:55.5410363Z 	at org.gradle.internal.execution.steps.BroadcastChangingOutputsStep.execute(BroadcastChangingOutputsStep.java:61)
2026-12-28T09:18:55.5411885Z 	at org.gradle.internal.execution.steps.BroadcastChangingOutputsStep.execute(BroadcastChangingOutputsStep.java:26)
2026-12-28T09:18:55.5413717Z 	at org.gradle.internal.execution.steps.CaptureOutputsAfterExecutionStep.execute(CaptureOutputsAfterExecutionStep.java:69)
2026-12-28T09:18:55.5415624Z 	at org.gradle.internal.execution.steps.CaptureOutputsAfterExecutionStep.execute(CaptureOutputsAfterExecutionStep.java:46)
2026-12-28T09:18:55.5417228Z 	at org.gradle.internal.execution.steps.ResolveInputChangesStep.execute(ResolveInputChangesStep.java:40)
2026-12-28T09:18:55.5418604Z 	at org.gradle.internal.execution.steps.ResolveInputChangesStep.execute(ResolveInputChangesStep.java:29)
2026-12-28T09:18:55.5420012Z 	at org.gradle.internal.execution.steps.BuildCacheStep.executeWithoutCache(BuildCacheStep.java:189)
2026-12-28T09:18:55.5421353Z 	at org.gradle.internal.execution.steps.BuildCacheStep.lambda$execute$1(BuildCacheStep.java:75)
2026-12-28T09:18:55.5422445Z 	at org.gradle.internal.Either$Right.fold(Either.java:175)
2026-12-28T09:18:55.5423567Z 	at org.gradle.internal.execution.caching.CachingState.fold(CachingState.java:62)
2026-12-28T09:18:55.5424754Z 	at org.gradle.internal.execution.steps.BuildCacheStep.execute(BuildCacheStep.java:73)
2026-12-28T09:18:55.5426006Z 	at org.gradle.internal.execution.steps.BuildCacheStep.execute(BuildCacheStep.java:48)
2026-12-28T09:18:55.5427273Z 	at org.gradle.internal.execution.steps.StoreExecutionStateStep.execute(StoreExecutionStateStep.java:46)
2026-12-28T09:18:55.5428658Z 	at org.gradle.internal.execution.steps.StoreExecutionStateStep.execute(StoreExecutionStateStep.java:35)
2026-12-28T09:18:55.5430323Z 	at org.gradle.internal.execution.steps.SkipUpToDateStep.executeBecause(SkipUpToDateStep.java:75)
2026-12-28T09:18:55.5431668Z 	at org.gradle.internal.execution.steps.SkipUpToDateStep.lambda$execute$2(SkipUpToDateStep.java:53)
2026-12-28T09:18:55.5433387Z 	at org.gradle.internal.execution.steps.SkipUpToDateStep.execute(SkipUpToDateStep.java:53)
2026-12-28T09:18:55.5434603Z 	at org.gradle.internal.execution.steps.SkipUpToDateStep.execute(SkipUpToDateStep.java:35)
2026-12-28T09:18:55.5436236Z 	at org.gradle.internal.execution.steps.legacy.MarkSnapshottingInputsFinishedStep.execute(MarkSnapshottingInputsFinishedStep.java:37)
2026-12-28T09:18:55.5438134Z 	at org.gradle.internal.execution.steps.legacy.MarkSnapshottingInputsFinishedStep.execute(MarkSnapshottingInputsFinishedStep.java:27)
2026-12-28T09:18:55.5439933Z 	at org.gradle.internal.execution.steps.ResolveIncrementalCachingStateStep.executeDelegate(ResolveIncrementalCachingStateStep.java:49)
2026-12-28T09:18:55.5441716Z 	at org.gradle.internal.execution.steps.ResolveIncrementalCachingStateStep.executeDelegate(ResolveIncrementalCachingStateStep.java:27)
2026-12-28T09:18:55.5443561Z 	at org.gradle.internal.execution.steps.AbstractResolveCachingStateStep.execute(AbstractResolveCachingStateStep.java:71)
2026-12-28T09:18:55.5445133Z 	at org.gradle.internal.execution.steps.AbstractResolveCachingStateStep.execute(AbstractResolveCachingStateStep.java:39)
2026-12-28T09:18:55.5446472Z 	at org.gradle.internal.execution.steps.ResolveChangesStep.execute(ResolveChangesStep.java:65)
2026-12-28T09:18:55.5447659Z 	at org.gradle.internal.execution.steps.ResolveChangesStep.execute(ResolveChangesStep.java:36)
2026-12-28T09:18:55.5448845Z 	at org.gradle.internal.execution.steps.ValidateStep.execute(ValidateStep.java:107)
2026-12-28T09:18:55.5450130Z 	at org.gradle.internal.execution.steps.ValidateStep.execute(ValidateStep.java:56)
2026-12-28T09:18:55.5451571Z 	at org.gradle.internal.execution.steps.AbstractCaptureStateBeforeExecutionStep.execute(AbstractCaptureStateBeforeExecutionStep.java:64)
2026-12-28T09:18:55.5453064Z 	at org.gradle.internal.execution.steps.AbstractCaptureStateBeforeExecutionStep.execute(AbstractCaptureStateBeforeExecutionStep.java:43)
2026-12-28T09:18:55.5454195Z 	at org.gradle.internal.execution.steps.AbstractSkipEmptyWorkStep.executeWithNonEmptySources(AbstractSkipEmptyWorkStep.java:125)
2026-12-28T09:18:55.5455178Z 	at org.gradle.internal.execution.steps.AbstractSkipEmptyWorkStep.execute(AbstractSkipEmptyWorkStep.java:61)
2026-12-28T09:18:55.5456049Z 	at org.gradle.internal.execution.steps.AbstractSkipEmptyWorkStep.execute(AbstractSkipEmptyWorkStep.java:36)
2026-12-28T09:18:55.5457176Z 	at org.gradle.internal.execution.steps.legacy.MarkSnapshottingInputsStartedStep.execute(MarkSnapshottingInputsStartedStep.java:38)
2026-12-28T09:18:55.5458184Z 	at org.gradle.internal.execution.steps.LoadPreviousExecutionStateStep.execute(LoadPreviousExecutionStateStep.java:36)
2026-12-28T09:18:55.5459152Z 	at org.gradle.internal.execution.steps.LoadPreviousExecutionStateStep.execute(LoadPreviousExecutionStateStep.java:23)
2026-12-28T09:18:55.5460064Z 	at org.gradle.internal.execution.steps.HandleStaleOutputsStep.execute(HandleStaleOutputsStep.java:75)
2026-12-28T09:18:55.5460908Z 	at org.gradle.internal.execution.steps.HandleStaleOutputsStep.execute(HandleStaleOutputsStep.java:41)
2026-12-28T09:18:55.5461814Z 	at org.gradle.internal.execution.steps.AssignMutableWorkspaceStep.lambda$execute$0(AssignMutableWorkspaceStep.java:35)
2026-12-28T09:18:55.5462648Z 	at org.gradle.api.internal.tasks.execution.TaskExecution$4.withWorkspace(TaskExecution.java:289)
2026-12-28T09:18:55.5463743Z 	at org.gradle.internal.execution.steps.AssignMutableWorkspaceStep.execute(AssignMutableWorkspaceStep.java:31)
2026-12-28T09:18:55.5464665Z 	at org.gradle.internal.execution.steps.AssignMutableWorkspaceStep.execute(AssignMutableWorkspaceStep.java:22)
2026-12-28T09:18:55.5465501Z 	at org.gradle.internal.execution.steps.ChoosePipelineStep.execute(ChoosePipelineStep.java:40)
2026-12-28T09:18:55.5466271Z 	at org.gradle.internal.execution.steps.ChoosePipelineStep.execute(ChoosePipelineStep.java:23)
2026-12-28T09:18:55.5467230Z 	at org.gradle.internal.execution.steps.ExecuteWorkBuildOperationFiringStep.lambda$execute$2(ExecuteWorkBuildOperationFiringStep.java:67)
2026-12-28T09:18:55.5468304Z 	at org.gradle.internal.execution.steps.ExecuteWorkBuildOperationFiringStep.execute(ExecuteWorkBuildOperationFiringStep.java:67)
2026-12-28T09:18:55.5469356Z 	at org.gradle.internal.execution.steps.ExecuteWorkBuildOperationFiringStep.execute(ExecuteWorkBuildOperationFiringStep.java:39)
2026-12-28T09:18:55.5470334Z 	at org.gradle.internal.execution.steps.IdentityCacheStep.execute(IdentityCacheStep.java:46)
2026-12-28T09:18:55.5471095Z 	at org.gradle.internal.execution.steps.IdentityCacheStep.execute(IdentityCacheStep.java:34)
2026-12-28T09:18:55.5471906Z 	at org.gradle.internal.execution.steps.IdentifyStep.execute(IdentifyStep.java:48)
2026-12-28T09:18:55.5472589Z 	at org.gradle.internal.execution.steps.IdentifyStep.execute(IdentifyStep.java:35)
2026-12-28T09:18:55.5473595Z 	at org.gradle.internal.execution.impl.DefaultExecutionEngine$1.execute(DefaultExecutionEngine.java:61)
2026-12-28T09:18:55.5474597Z 	at org.gradle.api.internal.tasks.execution.ExecuteActionsTaskExecuter.executeIfValid(ExecuteActionsTaskExecuter.java:127)
2026-12-28T09:18:55.5475574Z 	at org.gradle.api.internal.tasks.execution.ExecuteActionsTaskExecuter.execute(ExecuteActionsTaskExecuter.java:116)
2026-12-28T09:18:55.5476521Z 	at org.gradle.api.internal.tasks.execution.FinalizePropertiesTaskExecuter.execute(FinalizePropertiesTaskExecuter.java:46)
2026-12-28T09:18:55.5477535Z 	at org.gradle.api.internal.tasks.execution.ResolveTaskExecutionModeExecuter.execute(ResolveTaskExecutionModeExecuter.java:51)
2026-12-28T09:18:55.5478631Z 	at org.gradle.api.internal.tasks.execution.SkipTaskWithNoActionsExecuter.execute(SkipTaskWithNoActionsExecuter.java:57)
2026-12-28T09:18:55.5479534Z 	at org.gradle.api.internal.tasks.execution.SkipOnlyIfTaskExecuter.execute(SkipOnlyIfTaskExecuter.java:74)
2026-12-28T09:18:55.5480413Z 	at org.gradle.api.internal.tasks.execution.CatchExceptionTaskExecuter.execute(CatchExceptionTaskExecuter.java:36)
2026-12-28T09:18:55.5481321Z 	at org.gradle.api.internal.tasks.execution.EventFiringTaskExecuter$1.executeTask(EventFiringTaskExecuter.java:77)
2026-12-28T09:18:55.5482200Z 	at org.gradle.api.internal.tasks.execution.EventFiringTaskExecuter$1.call(EventFiringTaskExecuter.java:55)
2026-12-28T09:18:55.5483163Z 	at org.gradle.api.internal.tasks.execution.EventFiringTaskExecuter$1.call(EventFiringTaskExecuter.java:52)
2026-12-28T09:18:55.5484216Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:209)
2026-12-28T09:18:55.5485301Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:204)
2026-12-28T09:18:55.5486271Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:66)
2026-12-28T09:18:55.5487148Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.5488009Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:166)
2026-12-28T09:18:55.5488909Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:59)
2026-12-28T09:18:55.5489749Z 	at org.gradle.internal.operations.DefaultBuildOperationRunner.call(DefaultBuildOperationRunner.java:53)
2026-12-28T09:18:55.5490627Z 	at org.gradle.api.internal.tasks.execution.EventFiringTaskExecuter.execute(EventFiringTaskExecuter.java:52)
2026-12-28T09:18:55.5491414Z 	at org.gradle.execution.plan.LocalTaskNodeExecutor.execute(LocalTaskNodeExecutor.java:42)
2026-12-28T09:18:55.5492336Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$InvokeNodeExecutorsAction.execute(DefaultTaskExecutionGraph.java:331)
2026-12-28T09:18:55.5493467Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$InvokeNodeExecutorsAction.execute(DefaultTaskExecutionGraph.java:318)
2026-12-28T09:18:55.5494545Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$BuildOperationAwareExecutionAction.lambda$execute$0(DefaultTaskExecutionGraph.java:314)
2026-12-28T09:18:55.5495467Z 	at org.gradle.internal.operations.CurrentBuildOperationRef.with(CurrentBuildOperationRef.java:85)
2026-12-28T09:18:55.5496449Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$BuildOperationAwareExecutionAction.execute(DefaultTaskExecutionGraph.java:314)
2026-12-28T09:18:55.5497527Z 	at org.gradle.execution.taskgraph.DefaultTaskExecutionGraph$BuildOperationAwareExecutionAction.execute(DefaultTaskExecutionGraph.java:303)
2026-12-28T09:18:55.5498488Z 	at org.gradle.execution.plan.DefaultPlanExecutor$ExecutorWorker.execute(DefaultPlanExecutor.java:459)
2026-12-28T09:18:55.5499243Z 	at org.gradle.execution.plan.DefaultPlanExecutor$ExecutorWorker.run(DefaultPlanExecutor.java:376)
2026-12-28T09:18:55.5500070Z 	at org.gradle.internal.concurrent.ExecutorPolicy$CatchAndRecordFailures.onExecute(ExecutorPolicy.java:64)
2026-12-28T09:18:55.5500877Z 	at org.gradle.internal.concurrent.AbstractManagedExecutor$1.run(AbstractManagedExecutor.java:48)
2026-12-28T09:18:55.5501274Z 
2026-12-28T09:18:55.5501284Z 
2026-12-28T09:18:55.5501457Z BUILD FAILED in 16s
2026-12-28T09:18:55.6460659Z ##[error]Process completed with exit code 1.

=== Build ALVYRON-TOOLS (Debug APK)/12_Failure Diagnostics.txt ===
﻿2026-12-28T09:18:55.6509926Z ##[group]Run echo "=== FAILURE DIAGNOSTICS ==="
2026-12-28T09:18:55.6510439Z [36;1mecho "=== FAILURE DIAGNOSTICS ==="[0m
2026-12-28T09:18:55.6510854Z [36;1mecho "JAVA_HOME=${JAVA_HOME:-<unset>}"[0m
2026-12-28T09:18:55.6511292Z [36;1mecho "ANDROID_HOME=${ANDROID_HOME:-<unset>}"[0m
2026-12-28T09:18:55.6511848Z [36;1mecho "ANDROID_SDK_ROOT=${ANDROID_SDK_ROOT:-<unset>}"[0m
2026-12-28T09:18:55.6512268Z [36;1mjava -version 2>&1 || true[0m
2026-12-28T09:18:55.6512679Z [36;1mSDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"[0m
2026-12-28T09:18:55.6513571Z [36;1mif [ -n "$SDK_ROOT" ] && [ -d "$SDK_ROOT" ]; then[0m
2026-12-28T09:18:55.6513978Z [36;1m  echo "--- Licenses ($SDK_ROOT/licenses) ---"[0m
2026-12-28T09:18:55.6514388Z [36;1m  ls -la "$SDK_ROOT/licenses" 2>&1 || true[0m
2026-12-28T09:18:55.6515075Z [36;1m  SDKMANAGER_BIN=$(command -v sdkmanager || find "$SDK_ROOT/cmdline-tools" -type f -name sdkmanager 2>/dev/null | sort -V | tail -n 1 || true)[0m
2026-12-28T09:18:55.6515764Z [36;1m  if [ -n "$SDKMANAGER_BIN" ]; then[0m
2026-12-28T09:18:55.6516265Z [36;1m    echo "--- Installed SDK Packages ---"[0m
2026-12-28T09:18:55.6516752Z [36;1m    INSTALLED=$("$SDKMANAGER_BIN" --list_installed 2>&1 || true)[0m
2026-12-28T09:18:55.6517212Z [36;1m    echo "$INSTALLED"[0m
2026-12-28T09:18:55.6517610Z [36;1m    echo "--- Required Packages Check ---"[0m
2026-12-28T09:18:55.6518123Z [36;1m    for pkg in "platform-tools" "platforms;android-35" "build-tools;35.0.0"; do[0m
2026-12-28T09:18:55.6518665Z [36;1m      if ! grep -Fq "$pkg" <<< "$INSTALLED"; then[0m
2026-12-28T09:18:55.6519106Z [36;1m        echo "MISSING PACKAGE: $pkg"[0m
2026-12-28T09:18:55.6519503Z [36;1m      fi[0m
2026-12-28T09:18:55.6519816Z [36;1m    done[0m
2026-12-28T09:18:55.6520138Z [36;1m  fi[0m
2026-12-28T09:18:55.6520459Z [36;1mfi[0m
2026-12-28T09:18:55.6542965Z shell: /usr/bin/bash -e {0}
2026-12-28T09:18:55.6543552Z env:
2026-12-28T09:18:55.6543977Z   JAVA_HOME: /opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/17.0.21-2/x64
2026-12-28T09:18:55.6544546Z   JAVA_HOME_17_X64: /opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/17.0.21-2/x64
2026-12-28T09:18:55.6545012Z   ANDROID_HOME: /usr/local/lib/android/sdk
2026-12-28T09:18:55.6545408Z   ANDROID_SDK_ROOT: /usr/local/lib/android/sdk
2026-12-28T09:18:55.6545836Z   GRADLE_ACTION_ID: gradle/actions/setup-gradle
2026-12-28T09:18:55.6546237Z   GRADLE_USER_HOME: /home/runner/.gradle
2026-12-28T09:18:55.6546609Z   GRADLE_BUILD_ACTION_SETUP_COMPLETED: true
2026-12-28T09:18:55.6546989Z   GRADLE_BUILD_ACTION_CACHE_RESTORED: true
2026-12-28T09:18:55.6547503Z   DEVELOCITY_INJECTION_INIT_SCRIPT_NAME: gradle-actions.inject-develocity.init.gradle
2026-12-28T09:18:55.6548045Z   DEVELOCITY_INJECTION_CUSTOM_VALUE: gradle-actions
2026-12-28T09:18:55.6548444Z   GITHUB_DEPENDENCY_GRAPH_ENABLED: false
2026-12-28T09:18:55.6548830Z ##[endgroup]
2026-12-28T09:18:55.6591203Z === FAILURE DIAGNOSTICS ===
2026-12-28T09:18:55.6592135Z JAVA_HOME=/opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/17.0.21-2/x64
2026-12-28T09:18:55.6593137Z ANDROID_HOME=/usr/local/lib/android/sdk
2026-12-28T09:18:55.6593818Z ANDROID_SDK_ROOT=/usr/local/lib/android/sdk
2026-12-28T09:18:55.7040139Z openjdk version "17.0.21.1" 2026-11-17
2026-12-28T09:18:55.7044046Z OpenJDK Runtime Environment Temurin-17.0.21.1+2 (build 17.0.21.1+2)
2026-12-28T09:18:55.7045401Z OpenJDK 64-Bit Server VM Temurin-17.0.21.1+2 (build 17.0.21.1+2, mixed mode, sharing)
2026-12-28T09:18:55.7190502Z --- Licenses (/usr/local/lib/android/sdk/licenses) ---
2026-12-28T09:18:55.7191334Z total 40
2026-12-28T09:18:55.7192426Z drwxrwxrwx  2 root   root   4096 Dec 28 09:18 .
2026-12-28T09:18:55.7193277Z drwxrwxrwx 11 root   root   4096 Dec 28 09:17 ..
2026-12-28T09:18:55.7194282Z -rw-r--r--  1 runner runner   41 Dec 28 09:18 android-googletv-license
2026-12-28T09:18:55.7195211Z -rw-r--r--  1 runner runner   41 Dec 28 09:18 android-googlexr-license
2026-12-28T09:18:55.7196195Z -rw-r--r--  1 runner runner   41 Dec 28 09:18 android-sdk-arm-dbt-license
2026-12-28T09:18:55.7197493Z -rwxrwxrwx  1 root   root     41 Dec 14 21:39 android-sdk-license
2026-12-28T09:18:55.7198495Z -rw-r--r--  1 runner runner   41 Dec 28 09:18 android-sdk-preview-license
2026-12-28T09:18:55.7199402Z -rw-r--r--  1 runner runner   41 Dec 28 09:18 google-gdk-license
2026-12-28T09:18:55.7200310Z -rw-r--r--  1 runner runner   41 Dec 28 09:18 microxr-sysimage-license
2026-12-28T09:18:55.7201424Z -rw-r--r--  1 runner runner   41 Dec 28 09:18 mips-android-sysimage-license
2026-12-28T09:18:55.7202339Z --- Installed SDK Packages ---
2026-12-28T09:18:56.8151242Z Loading package information...                                                  
2026-12-28T09:18:56.8153157Z Loading local repository...                                                     
2026-12-28T09:18:56.8153904Z [=========                              ] 25% Loading local repository...       
2026-12-28T09:18:56.8154607Z [=========                              ] 25% Fetch remote repository...        
2026-12-28T09:18:56.8155312Z [=======================================] 100% Fetch remote repository...       
2026-12-28T09:18:56.8155923Z Installed packages:
2026-12-28T09:18:56.8156714Z   Path                               | Version       | Description                      | Location                          
2026-12-28T09:18:56.8157611Z   -------                            | -------       | -------                          | -------                           
2026-12-28T09:18:56.8158538Z   build-tools;34.0.0                 | 34.0.0        | Android SDK Build-Tools 34       | build-tools/34.0.0                
2026-12-28T09:18:56.8159483Z   build-tools;35.0.0                 | 35.0.0        | Android SDK Build-Tools 35       | build-tools/35.0.0                
2026-12-28T09:18:56.8160389Z   build-tools;35.0.1                 | 35.0.1        | Android SDK Build-Tools 35.0.1   | build-tools/35.0.1                
2026-12-28T09:18:56.8161380Z   build-tools;36.0.0                 | 36.0.0        | Android SDK Build-Tools 36       | build-tools/36.0.0                
2026-12-28T09:18:56.8162361Z   build-tools;36.1.0                 | 36.1.0        | Android SDK Build-Tools 36.1     | build-tools/36.1.0                
2026-12-28T09:18:56.8163771Z   build-tools;37.0.0                 | 37.0.0        | Android SDK Build-Tools 37       | build-tools/37.0.0                
2026-12-28T09:18:56.8164657Z   cmake;3.31.5                       | 3.31.5        | CMake 3.31.5                     | cmake/3.31.5                      
2026-12-28T09:18:56.8165538Z   cmake;4.1.2                        | 4.1.2         | CMake 4.1.2                      | cmake/4.1.2                       
2026-12-28T09:18:56.8166483Z   extras;android;m2repository        | 47.0.0        | Android Support Repository       | extras/android/m2repository       
2026-12-28T09:18:56.8167533Z   extras;google;google_play_services | 49            | Google Play services             | extras/google/google_play_services
2026-12-28T09:18:56.8168513Z   extras;google;m2repository         | 58            | Google Repository                | extras/google/m2repository        
2026-12-28T09:18:56.8169503Z   ndk;27.3.13750724                  | 27.3.13750724 | NDK (Side by side) 27.3.13750724 | ndk/27.3.13750724                 
2026-12-28T09:18:56.8170449Z   ndk;29.0.14206865                  | 29.0.14206865 | NDK (Side by side) 29.0.14206865 | ndk/29.0.14206865                 
2026-12-28T09:18:56.8171402Z   ndk;30.0.16248370                  | 30.0.16248370 | NDK (Side by side) 30.0.16248370 | ndk/30.0.16248370                 
2026-12-28T09:18:56.8172385Z   platform-tools                     | 37.0.3        | Android SDK Platform-Tools       | platform-tools                    
2026-12-28T09:18:56.8173514Z   platforms;android-34               | 3             | Android SDK Platform 34          | platforms/android-34              
2026-12-28T09:18:56.8174492Z   platforms;android-34-ext10         | 1             | Android SDK Platform 34-ext10    | platforms/android-34-ext10        
2026-12-28T09:18:56.8175960Z   platforms;android-34-ext11         | 1             | Android SDK Platform 34-ext11    | platforms/android-34-ext11        
2026-12-28T09:18:56.8177361Z   platforms;android-34-ext12         | 1             | Android SDK Platform 34-ext12    | platforms/android-34-ext12        
2026-12-28T09:18:56.8178538Z   platforms;android-34-ext8          | 1             | Android SDK Platform 34-ext8     | platforms/android-34-ext8         
2026-12-28T09:18:56.8179525Z   platforms;android-35               | 2             | Android SDK Platform 35          | platforms/android-35              
2026-12-28T09:18:56.8180725Z   platforms;android-35-ext14         | 1             | Android SDK Platform 35-ext14    | platforms/android-35-ext14        
2026-12-28T09:18:56.8181940Z   platforms;android-35-ext15         | 1             | Android SDK Platform 35-ext15    | platforms/android-35-ext15        
2026-12-28T09:18:56.8183341Z   platforms;android-36               | 2             | Android SDK Platform 36          | platforms/android-36              
2026-12-28T09:18:56.8184419Z   platforms;android-36-ext18         | 1             | Android SDK Platform 36-ext18    | platforms/android-36-ext18        
2026-12-28T09:18:56.8185517Z   platforms;android-36-ext19         | 1             | Android SDK Platform 36-ext19    | platforms/android-36-ext19        
2026-12-28T09:18:56.8186808Z   platforms;android-36.1             | 1             | Android SDK Platform 36.1        | platforms/android-36.1            
2026-12-28T09:18:56.8187862Z   platforms;android-37.0             | 2             | Android SDK Platform 37.0        | platforms/android-37.0            
2026-12-28T09:18:56.8188872Z   platforms;android-37.1             | 1             | Android SDK Platform 37.1        | platforms/android-37.1            
2026-12-28T09:18:56.8189882Z   platforms;android-37.2             | 2             | Android SDK Platform 37.2        | platforms/android-37.2            
2026-12-28T09:18:56.8191048Z   platforms;android-37.2-beta1       | 1             | Android SDK Platform 37.2-beta1  | platforms/android-37.2-beta1      
2026-12-28T09:18:56.8192072Z   platforms;android-37.2-beta2       | 2             | Android SDK Platform 37.2-beta2  | platforms/android-37.2-beta2      
2026-12-28T09:18:56.8193237Z   platforms;android-37.2-beta3       | 3             | Android SDK Platform 37.2-beta3  | platforms/android-37.2-beta3      
2026-12-28T09:18:56.8194263Z   platforms;android-37.2-ext25       | 1             | Android SDK Platform 37.2-ext25  | platforms/android-37.2-ext25      
2026-12-28T09:18:56.8195390Z   platforms;android-38.0-beta1       | 1             | Android SDK Platform 38.0-beta1  | platforms/android-38.0-beta1      
2026-12-28T09:18:56.8196092Z --- Required Packages Check ---

=== Build ALVYRON-TOOLS (Debug APK)/26_Post Setup Gradle 8.11.1.txt ===
﻿2026-12-28T09:18:56.8339890Z Post job cleanup.
2026-12-28T09:18:57.0656872Z In post-action step
2026-12-28T09:18:57.0658370Z ##[group]Stopping Gradle daemons
2026-12-28T09:18:57.0659780Z Stopping Gradle daemons for /home/runner/work/_temp/.gradle-actions/gradle-installations/installs/gradle-8.11.1
2026-12-28T09:18:57.0661369Z [command]/home/runner/work/_temp/.gradle-actions/gradle-installations/installs/gradle-8.11.1/bin/gradle --stop
2026-12-28T09:18:57.9629629Z No Gradle daemons are running.
2026-12-28T09:18:57.9705689Z ##[endgroup]
2026-12-28T09:18:57.9706885Z Not performing cache-cleanup due to build failure
2026-12-28T09:18:57.9708158Z ##[group]Caching Gradle state
2026-12-28T09:18:59.3198273Z [command]/usr/bin/tar --posix -cf cache.tzst --exclude cache.tzst -P -C /home/runner/work/alvyron-tools/alvyron-tools --files-from manifest.txt --use-compress-program zstdmt
2026-12-28T09:18:59.8874159Z Sent 1610738 of 1610738 (100.0%), 4.3 MBs/sec
2026-12-28T09:19:00.0495879Z Saved cache entry with key gradle-home-v1|Linux-X64|build-apk[7143c3df327321bd4511ac0d3a77632d]-9198bbceee704456dde7eab25e77aca44d7b85a0 from /home/runner/.gradle/caches,/home/runner/.gradle/notifications,/home/runner/.gradle/.setup-gradle in 746ms
2026-12-28T09:19:00.0498994Z ##[endgroup]
2026-12-28T09:19:00.0503617Z Generating Job Summary
2026-12-28T09:19:00.0516651Z Completed post-action step

=== Build ALVYRON-TOOLS (Debug APK)/27_Post Set up JDK 17.txt ===
﻿2026-12-28T09:19:00.0700615Z Post job cleanup.
2026-12-28T09:19:00.1896262Z (node:2837) [DEP0040] DeprecationWarning: The `punycode` module is deprecated. Please use a userland alternative instead.
2026-12-28T09:19:00.1898140Z (Use `node --trace-deprecation ...` to show where the warning was created)

=== Build ALVYRON-TOOLS (Debug APK)/28_Post Checkout Source.txt ===
﻿2026-12-28T09:19:00.2177137Z Post job cleanup.
2026-12-28T09:19:00.3163714Z [command]/usr/bin/git version
2026-12-28T09:19:00.3216291Z git version 2.56.1
2026-12-28T09:19:00.3276228Z Temporarily overriding HOME='/home/runner/work/_temp/6401cb9d-8ea3-457a-8b53-ae46d2631596' before making global git config changes
2026-12-28T09:19:00.3303803Z Adding repository directory to the temporary git global config as a safe directory
2026-12-28T09:19:00.3308663Z [command]/usr/bin/git config --global --add safe.directory /home/runner/work/alvyron-tools/alvyron-tools
2026-12-28T09:19:00.3354909Z [command]/usr/bin/git config --local --name-only --get-regexp core\.sshCommand
2026-12-28T09:19:00.3419663Z [command]/usr/bin/git submodule foreach --recursive sh -c "git config --local --name-only --get-regexp 'core\.sshCommand' && git config --local --unset-all 'core.sshCommand' || :"
2026-12-28T09:19:00.3873866Z [command]/usr/bin/git config --local --name-only --get-regexp http\.https\:\/\/github\.com\/\.extraheader
2026-12-28T09:19:00.3903367Z http.https://github.com/.extraheader
2026-12-28T09:19:00.4003910Z [command]/usr/bin/git config --local --unset-all http.https://github.com/.extraheader
2026-12-28T09:19:00.4075051Z [command]/usr/bin/git submodule foreach --recursive sh -c "git config --local --name-only --get-regexp 'http\.https\:\/\/github\.com\/\.extraheader' && git config --local --unset-all 'http.https://github.com/.extraheader' || :"
2026-12-28T09:19:00.4563465Z [command]/usr/bin/git config --local --name-only --get-regexp ^includeIf\.gitdir:
2026-12-28T09:19:00.4590306Z [command]/usr/bin/git submodule foreach --recursive git config --local --show-origin --name-only --get-regexp remote.origin.url

=== Build ALVYRON-TOOLS (Debug APK)/29_Complete job.txt ===
﻿2026-12-28T09:19:00.4895100Z Cleaning up orphan processes
2026-12-28T09:19:00.5102622Z ##[warning]Node.js 20 is deprecated. The following actions target Node.js 20 but are being forced to run on Node.js 24: actions/checkout@v4, actions/setup-java@v4, android-actions/setup-android@v3, gradle/actions/setup-gradle@v4. For more information see: https://github.blog/changelog/2025-09-19-deprecation-of-node-20-on-github-actions-runners/

