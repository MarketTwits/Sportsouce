require 'minitest/autorun'
require 'yaml'
require 'tmpdir'
require 'fileutils'
require 'open3'
require 'base64'

class AndroidReleaseWorkflowTest < Minitest::Test
  def setup
    @dev = YAML.load_file(File.join(__dir__, '../workflows/build-dev.yml')).fetch('jobs')
    @jobs = YAML.load_file(File.join(__dir__, '../workflows/app-release.yml')).fetch('jobs')
  end

  def dependencies(job)
    Array(@jobs.fetch(job)['needs'])
  end

  def test_release_jobs_only_run_build_and_configuration_checks
    files = Dir[File.join(__dir__, '../{workflows/*.yml,actions/*/action.yml}')]
    files << File.join(__dir__, 'build_android_release.sh')
    files.each do |file|
      commands = File.read(file)
      refute_match(/\bunittest\b|scripts\/test_\w+\.(rb|py)|--verify-packaged-updater|verify_web_distribution\.mjs/, commands, file)
      refute_match(/gradlew[^\n]*[ :](?:\w*Test|test|check|allTests)\b/, commands, file)
    end
    prod = YAML.load_file(File.join(__dir__, '../workflows/app-release.yml'))
    assert_equal 'read', prod.dig('permissions', 'contents')
    assert_equal 'write', @jobs.dig('publish-github-release', 'permissions', 'contents')
    assert_includes @jobs.fetch('prepare-release').to_s, 'publish_update_release.py --check-version'
    assert_includes File.read(File.join(__dir__, '../workflows/js-browser-deploy.yml')), 'check_web_deployment_order.py'
  end

  def test_gradle_jobs_create_the_same_config_files_as_local_builds
    %w[app-release build-dev js-browser-deploy].each do |name|
      workflow = YAML.load_file(File.join(__dir__, "../workflows/#{name}.yml"))
      workflow.fetch('jobs').each_value do |job|
        steps = job.fetch('steps')
        gradle = steps.index { |step| step.fetch('run', '').match?(/gradlew|build_android_release|measure_web_build/) }
        next unless gradle

        config = steps.index { |step| step['uses'] == './.github/actions/configure-sportsauce' }
        refute_nil config
        assert_operator config, :<, gradle
        setup = steps.index { |step| step['uses'] == './.github/actions/setup-build' }
        refute_nil setup
        assert_operator setup, :<, gradle

        env = workflow.fetch('env', {}).merge(job.fetch('env', {})).merge(steps[config].fetch('env', {}))
        %w[SPORTSAUCE_PROD_CONFIG SPORTSAUCE_DEV_CONFIG].each do |secret|
          assert_equal "${{ secrets.#{secret} }}", env[secret]
        end
      end
    end

    action = YAML.load_file(File.join(__dir__, '../actions/configure-sportsauce/action.yml'))
    script = action.fetch('runs').fetch('steps').first.fetch('run')
    Dir.mktmpdir do |dir|
      env = { 'SPORTSAUCE_PROD_CONFIG' => 'com.sportsauce.api.path=https://prod.example',
              'SPORTSAUCE_DEV_CONFIG' => "com.sportsauce.api.path=https://dev.example\ncom.sportsauce.website=https://web.example" }
      _, stderr, status = Open3.capture3(env, 'bash', '-c', script, chdir: dir)
      assert status.success?, stderr
      assert_equal env.fetch('SPORTSAUCE_PROD_CONFIG') + "\n", File.read(File.join(dir, 'secrets.properties'))
      assert_equal env.fetch('SPORTSAUCE_DEV_CONFIG') + "\n", File.read(File.join(dir, 'secrets.dev.properties'))
    end
  end

  def action_steps(name)
    YAML.load_file(File.join(__dir__, "../actions/#{name}/action.yml")).fetch('runs').fetch('steps')
  end

  def build_step(job)
    job.fetch('steps').find { |step| step.fetch('run', '').include?('build_android_release.sh') }
  end

  def test_android_setup_and_secret_mapping
    [@dev.fetch('android'), @jobs.fetch('build-android-github-release'), @jobs.fetch('build-android-google-play-release')].each do |job|
      steps = job.fetch('steps')
      step = build_step(job)
      setup = steps.index { |s| s['uses'] == './.github/actions/setup-build' }
      assert_operator setup, :<, steps.index(step)
      assert_equal 'true', steps[setup].dig('with', 'android')
      dev = job.equal?(@dev.fetch('android'))
      prefix = dev ? 'SPORTSAUCE_DEV_' : 'SPORTSAUCE_ANDROID_'
      {'KEYSTORE_BASE64' => dev ? 'KEYSTORE_BASE64' : 'STORE_FILE',
       'STORE_PASSWORD64' => 'STORE_PASSWORD', 'KEY_ALIAS64' => 'KEY_ALIAS', 'KEY_PASSWORD64' => 'KEY_PASSWORD'}.each do |key, suffix|
        assert_equal "${{ secrets.#{prefix}#{suffix} }}", step.dig('env', key)
      end
      %w[TRACER_APPLICATION_TOKEN TRACER_PLUGIN_TOKEN].each do |name|
        assert_equal "${{ secrets.#{dev ? prefix : ''}#{name} }}", step.dig('env', name)
      end
    end
    setup = action_steps('setup-build')
    assert_equal '21', setup.first.dig('with', 'java-version')
    assert_includes setup.last.fetch('run'), '$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager'
  end

  # Stop at Gradle, with a scratch config and no real signing or upload credentials.
  def simulate_build(job, platform, overrides = {})
    step = build_step(job)
    Dir.mktmpdir do |dir|
      env = step.fetch('env').keys.to_h { |name| [name, Base64.strict_encode64("test #{name}=$!")] }
      env.merge!('VERSION_NAME' => '2.1.0', 'VERSION_CODE' => '123', 'PLATFORM' => platform,
                 'RUNNER_TEMP' => dir, 'KEYSTORE_BASE64' => Base64.strict_encode64('fixture-keystore'))
      env.merge!(overrides)
      config = job.equal?(@dev.fetch('android')) ? 'secrets.dev.properties' : 'secrets.properties'
      File.write(File.join(dir, config), "original\n")
      wrapper = File.join(dir, 'gradlew')
      File.write(wrapper, <<~BASH)
        #!/bin/bash
        set -e
        test "$(cat "$(sed -n 's/^storeFile=//p' #{config})")" = fixture-keystore
        grep -Fxq "storePassword64=$STORE_PASSWORD64" #{config}
        grep -Fxq "keyAlias64=$KEY_ALIAS64" #{config}
        grep -Fxq "keyPassword64=$KEY_PASSWORD64" #{config}
        printf '%s\\n' "$@"
        exit 42
      BASH
      FileUtils.chmod(0o700, wrapper)
      command = step.fetch('run').sub('.github/scripts/build_android_release.sh', '"$BUILD_SCRIPT"')
      env['BUILD_SCRIPT'] = File.join(__dir__, 'build_android_release.sh')
      out, err, status = Open3.capture3(env, 'bash', '-c', command, chdir: dir)
      assert_empty Dir.glob(File.join(dir, 'sportsauce-*'))
      assert_equal "original\n", File.read(File.join(dir, config))
      [status.exitstatus, out.lines.map(&:chomp), err]
    end
  end

  def test_gradle_tasks_and_tracer_mapping
    dev = @dev.fetch('android')
    assert_equal '${{ inputs.platform }}', build_step(dev).dig('env', 'PLATFORM')
    [[dev, 'android', 'assembleDevGithubRelease'], [dev, 'both', 'assembleDevGithubRelease'],
     [dev, 'android-play-bundle', 'bundleDevGooglePlayRelease'],
     [dev, 'android-play-internal', 'bundleDevGooglePlayRelease'],
     [@jobs.fetch('build-android-github-release'), '', 'assembleProdGithubRelease'],
     [@jobs.fetch('build-android-google-play-release'), '', 'bundleProdGooglePlayRelease']].each do |job, mode, task|
      code, args, err = simulate_build(job, mode)
      assert_equal 42, code, err
      expected = [":instances:app-android:#{task}", '--no-configuration-cache']
      expected += %w[-x :instances:app-android:uploadTracerMappingForDevGooglePlayRelease] if mode == 'android-play-bundle'
      assert_equal expected, args
    end
    assert_equal 1, simulate_build(dev, 'unknown').first
    %w[TRACER_APPLICATION_TOKEN TRACER_PLUGIN_TOKEN].each do |name|
      code, output, = simulate_build(dev, 'android-play-bundle', name => '')
      assert_equal 1, code
      assert_includes output.join, name
    end
  end

  def test_dev_play_only_publishes_the_verified_dev_bundle_on_explicit_dispatch
    workflow = YAML.load_file(File.join(__dir__, '../workflows/build-dev.yml'))
    triggers = workflow['on'] || workflow.fetch(true)
    assert_equal ['workflow_dispatch'], triggers.keys
    platform = triggers.fetch('workflow_dispatch').fetch('inputs').fetch('platform')
    assert_equal 'android', platform.fetch('default')
    assert_includes platform.fetch('options'), 'android-play-bundle'
    assert_includes platform.fetch('options'), 'android-play-internal'
    assert_equal 'read', workflow.dig('permissions', 'contents')
    deploy = @dev.fetch('deploy-dev-internal')
    assert_equal "github.event_name == 'workflow_dispatch' && inputs.platform == 'android-play-internal'", deploy.fetch('if')
    assert_equal %w[prepare android], deploy.fetch('needs')
    android = @dev.fetch('android')
    assert_includes android.fetch('if'), "inputs.platform == 'android-play-bundle'"
    artifact = android.fetch('steps').find { |s| s.dig('with', 'path') == 'play-dev/' }
    assert_equal "inputs.platform == 'android-play-bundle' || inputs.platform == 'android-play-internal'", artifact.fetch('if')
    assert_equal '${{ !inputs.skip_google_play }}', @jobs.dig('build-android-google-play-release', 'if')
  end

  def test_only_deploy_jobs_can_publish_to_play_and_only_the_matching_artifact
    [[@dev, 'dev', 'android', 'deploy-dev-internal'],
     [@jobs, 'prod', 'build-android-google-play-release', 'deploy-to-google-play']].each do |jobs, dist, build, deploy|
      jobs.except(deploy).each_value do |job|
        refute_includes job.to_s, 'SPORTSAUCE_SERVICE_ACCOUNT_JSON'
        refute_includes job.to_s, 'publish-play-internal'
        refute_includes job.to_s, 'upload-google-play'
      end
      refute jobs.dig(deploy, 'concurrency', 'cancel-in-progress')
      steps = jobs.fetch(build).fetch('steps')
      upload = steps.find { |s| s.dig('with', 'path') == "play-#{dist}/" }
      assert_operator steps.index(build_step(jobs.fetch(build))), :<, steps.index(upload)
      assert_equal 'actions/upload-artifact@v4', upload.fetch('uses')
      assert_equal 'error', upload.dig('with', 'if-no-files-found')
      download, publish = jobs.dig(deploy, 'steps').last(2)
      assert_equal upload.dig('with', 'name'), download.dig('with', 'name')
      assert_equal "play-#{dist}", download.dig('with', 'path')
      assert_equal './.github/actions/publish-play-internal', publish['uses']
      assert_equal dist, publish.dig('with', 'distribution')
      assert_equal '${{ secrets.SPORTSAUCE_SERVICE_ACCOUNT_JSON }}', publish.dig('with', 'service-account-base64')
    end
    _, upload, cleanup = action_steps('publish-play-internal')
    assert_match %r{^r0adkll/upload-google-play@[0-9a-f]{40}$}, upload.fetch('uses')
    assert_equal 'internal', upload.dig('with', 'track')
    assert_equal 'completed', upload.dig('with', 'status')
    assert_equal '${{ steps.target.outputs.package }}', upload.dig('with', 'packageName')
    assert_equal '${{ steps.target.outputs.aab }}', upload.dig('with', 'releaseFiles')
    assert_equal 'always()', cleanup.fetch('if')
  end

  def test_play_targets_and_rejection_of_an_unexpected_service_account
    check, _, cleanup = action_steps('publish-play-internal')
    %w[dev prod].each do |dist|
      Dir.mktmpdir do |dir|
        fixture = '{"type":"service_account","client_email":"other@example.org","private_key":"-----BEGIN PRIVATE KEY-----fixture"}'
        output = File.join(dir, 'output')
        env = { 'RUNNER_TEMP' => dir, 'DISTRIBUTION' => dist, 'GITHUB_OUTPUT' => output,
                'PLAY_KEY_BASE64' => Base64.strict_encode64(fixture) }
        aab = "play-#{dist}/app-android-#{dist}-googlePlay-release.aab"
        notes = "play-#{dist}/whatsnew"
        FileUtils.mkdir_p(File.join(dir, notes))
        File.write(File.join(dir, aab), 'test')
        File.write(File.join(dir, notes, 'whatsnew-ru-RU'), 'test')
        File.write(File.join(dir, notes, 'whatsnew-en-US'), 'test') if dist == 'prod'
        out, err, status = Open3.capture3(env, 'bash', '-c', check.fetch('run'), chdir: dir)
        refute status.success?
        assert_includes out, 'differs from the verified release account'
        refute_includes out + err, 'fixture'
        package = dist == 'dev' ? 'com.markettwits.sportsouce.dev' : 'com.markettwits.sportsouce'
        assert_equal "package=#{package}\npriority=#{dist == 'dev' ? 0 : 2}\naab=#{aab}\nnotes=#{notes}/\n", File.read(output)
        assert Open3.capture3(env, 'bash', '-c', cleanup.fetch('run'), chdir: dir).last.success?
        refute File.exist?(File.join(dir, 'play-account.json'))
      end
    end
  end

  def test_workflows_read_the_shared_name_and_their_own_build_number
    dev_jobs = YAML.load_file(File.join(__dir__, '../workflows/build-dev.yml')).fetch('jobs')
    Dir.mktmpdir do |dir|
      scripts = File.join(dir, '.github/scripts')
      FileUtils.mkdir_p(scripts)
      FileUtils.cp(File.join(__dir__, 'read_app_version.py'), scripts)
      FileUtils.mkdir_p(File.join(dir, 'gradle'))
      File.write(File.join(dir, 'gradle/libs.versions.toml'), <<~TOML)
        [versions]
        versionCode = "27431"
        devVersionCode = "38102"
        versionName = "3.4.5" # shared app version
      TOML
      [[@jobs.fetch('prepare-release'), '27431'], [dev_jobs.fetch('prepare'), '38102']].each do |job, code|
        script = job.fetch('steps').find { |step| step['id'] == 'version' }.fetch('run')
        output = File.join(dir, 'output')
        File.write(output, '')
        _, stderr, status = Open3.capture3({ 'GITHUB_OUTPUT' => output }, 'bash', '-e', '-c', script, chdir: dir)
        assert status.success?, stderr
        assert_equal "version_name=3.4.5\nversion_code=#{code}\nrelease_id=3.4.5.#{code}\n", File.read(output)
      end
    end
  end

  def test_public_github_body_stays_english_while_app_snapshots_are_separate
    script = @jobs.fetch('prepare-release').fetch('steps')
                  .find { |step| step['name'] == 'Prepare release notes' }.fetch('run')
    Dir.mktmpdir do |dir|
      notes = File.join(dir, '.github/whatsnew')
      FileUtils.mkdir_p(notes)
      File.write(File.join(notes, 'whatsnew-en-US'), 'English notes $APP_VERSION')
      File.write(File.join(notes, 'whatsnew-ru-RU'), 'Русский текст $APP_VERSION')
      scripts = File.join(dir, '.github/scripts')
      FileUtils.mkdir_p(scripts)
      FileUtils.cp(File.join(__dir__, 'generate_update_notes.py'), scripts)
      output = File.join(dir, 'output')
      env = { 'GITHUB_OUTPUT' => output, 'RUNNER_TEMP' => dir, 'VERSION_NAME' => '1.2.3' }
      _, stderr, status = Open3.capture3(env,
        'bash', '-e', '-o', 'pipefail', '-c', script, chdir: dir)
      assert status.success?, stderr
      assert_includes File.read(output), 'English notes 1.2.3'
      refute_includes File.read(output), 'Русский текст'
      assert_equal 'Русский текст 1.2.3', File.read(File.join(dir, 'play-notes/whatsnew-ru-RU'))
    end
    publish = @jobs.fetch('publish-github-release').fetch('steps')
                   .find { |step| step['name'] == 'Verify and publish complete release' }
    assert_includes publish.fetch('run'), 'release-notes/whatsnew-ru-RU.txt'
    assert_includes publish.fetch('run'), 'release-notes/whatsnew-en-US.txt'
  end

  def ancestors(job)
    dependencies(job).flat_map { |dependency| [dependency, *ancestors(dependency)] }.uniq
  end

  def test_play_is_independent_of_github_and_desktop_jobs
    assert_includes ancestors('deploy-to-google-play'), 'build-android-google-play-release'
    %w[build-android-github-release build-desktop-macos-release build-desktop-windows-release publish-github-release].each do |job|
      refute_includes ancestors('deploy-to-google-play'), job
    end
    assert_includes ancestors('publish-github-release'), 'build-android-github-release'
    refute_includes ancestors('publish-github-release'), 'build-android-google-play-release'
  end

  def test_signing_continuity_gate_only_blocks_github_artifact
    github_steps = @jobs.fetch('build-android-github-release').fetch('steps')
    gate = github_steps.index { |step| step['name'] == 'Verify GitHub APK signing continuity' }
    upload = github_steps.index { |step| step.dig('with', 'name') == 'android-apk' }
    refute_nil gate
    refute_nil upload
    assert_operator gate, :<, upload
    assert github_steps[gate].fetch('run').include?('apksigner')
    assert github_steps[gate].fetch('run').include?('verify_apk_upgrade.py')
    refute @jobs.fetch('build-android-google-play-release').fetch('steps').any? { |step| step['name'] == 'Verify GitHub APK signing continuity' }
  end

  def test_apk_identity_gate_runs_before_github_upload
    steps = @jobs.fetch('build-android-github-release').fetch('steps')
    gate = steps.index(build_step(@jobs.fetch('build-android-github-release')))
    upload = steps.index { |step| step.dig('with', 'name') == 'android-apk' }
    refute_nil gate
    assert_operator gate, :<, upload
    assert_equal 'error', steps[upload].dig('with', 'if-no-files-found')
    script = File.read(File.join(__dir__, 'build_android_release.sh'))
    %w[verify_github_apk.py verify_android_manifest.py --verify-tracer verify_play_updater_mapping.py jarsigner keytool].each do |gate|
      assert_includes script, gate
    end
  end

  def test_android_can_publish_when_desktop_fails
    job = @jobs.fetch('publish-github-release')
    assert_includes job.fetch('if'), '!cancelled()'
    assert_includes job.fetch('if'), "needs.build-android-github-release.result == 'success'"
    refute_includes job.fetch('if'), "needs.build-desktop-macos-release.result == 'success'"
    refute_includes job.fetch('if'), "needs.build-desktop-windows-release.result == 'success'"
    steps = job.fetch('steps')
    %w[Download\ DMG\ artifact Download\ EXE\ artifact].each do |name|
      step = steps.find { |item| item['name'] == name }
      refute_nil step
      assert_includes step.fetch('if'), "needs.build-desktop-macos-release.result == 'success'"
      assert_includes step.fetch('if'), "needs.build-desktop-windows-release.result == 'success'"
      assert_equal true, step.fetch('continue-on-error')
    end
    resolver = steps.find { |item| item['name'] == 'Resolve release assets' }
    assert_includes resolver.fetch('env').fetch('DESKTOP_READY'), 'steps.desktop_dmg_download.outcome'
    assert_includes resolver.fetch('env').fetch('DESKTOP_READY'), 'steps.desktop_exe_download.outcome'
    assert_includes resolver.fetch('run'), 'desktop_ready=$DESKTOP_READY'
    inputs = steps.find { |item| item['name'] == 'Generate update manifest' }
    assert_includes inputs.fetch('run'), "desktop_ready=false"
    publish = steps.find { |item| item['name'] == 'Verify and publish complete release' }
    assert_includes publish.fetch('run'), 'assets=("$APK_PATH")'
  end

  def test_asset_resolution_falls_back_without_desktop_files
    script = @jobs.fetch('publish-github-release').fetch('steps')
                  .find { |step| step['name'] == 'Resolve release assets' }.fetch('run')
    Dir.mktmpdir do |dir|
      FileUtils.mkdir_p(File.join(dir, 'artifacts/android-apk'))
      File.write(File.join(dir, 'artifacts/android-apk/app.apk'), 'apk')
      output = File.join(dir, 'output')
      [false, true].each do |desktop_ready|
        File.write(output, '')
        env = { 'GITHUB_OUTPUT' => output, 'DESKTOP_READY' => desktop_ready.to_s }
        _, stderr, status = Open3.capture3(env, 'bash', '-e', '-o', 'pipefail', '-c', script, chdir: dir)
        assert status.success?, stderr
        assert_includes File.read(output), 'desktop_ready=false'
        assert_includes File.read(output), 'apk_path='
      end
      { 'desktop-dmg' => 'app.dmg', 'desktop-exe' => 'app.exe' }.each do |folder, name|
        FileUtils.mkdir_p(File.join(dir, 'artifacts', folder))
        path = File.join(dir, 'artifacts', folder, name)
        File.write(path, 'package')
        File.write("#{path}.architecture", 'arm64')
      end
      File.write(output, '')
      _, stderr, status = Open3.capture3({ 'GITHUB_OUTPUT' => output, 'DESKTOP_READY' => 'true' },
                                         'bash', '-e', '-o', 'pipefail', '-c', script, chdir: dir)
      assert status.success?, stderr
      assert_includes File.read(output), 'desktop_ready=true'
      assert_includes File.read(output), 'dmg_path='
      assert_includes File.read(output), 'exe_path='
    end
  end
end
