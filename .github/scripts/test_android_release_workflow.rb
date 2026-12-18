require 'minitest/autorun'
require 'yaml'
require 'tmpdir'
require 'fileutils'
require 'open3'
require 'base64'

class AndroidReleaseWorkflowTest < Minitest::Test
  def setup
    @jobs = YAML.load_file(File.join(__dir__, '../workflows/app-release.yml')).fetch('jobs')
  end

  def dependencies(job)
    Array(@jobs.fetch(job)['needs'])
  end

  def test_gradle_jobs_create_the_same_config_files_as_local_builds
    %w[app-release build-dev js-browser-deploy].each do |name|
      workflow = YAML.load_file(File.join(__dir__, "../workflows/#{name}.yml"))
      workflow.fetch('jobs').each_value do |job|
        steps = job.fetch('steps')
        gradle = steps.index { |step| step.fetch('run', '').include?('gradlew') }
        next unless gradle

        config = steps.index { |step| step['uses'] == './.github/actions/configure-sportsauce' }
        refute_nil config
        assert_operator config, :<, gradle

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

  def test_android_signing_uses_the_same_base64_format_for_dev_and_prod
    dev = YAML.load_file(File.join(__dir__, '../workflows/build-dev.yml')).fetch('jobs').fetch('android')
    jobs = [dev, @jobs.fetch('build-android-github-release'), @jobs.fetch('build-android-google-play-release')]
    jobs.each do |job|
      is_dev = job.equal?(dev)
      prefix = is_dev ? 'SPORTSAUCE_DEV_' : 'SPORTSAUCE_ANDROID_'
      config = is_dev ? 'secrets.dev.properties' : 'secrets.properties'
      step = job.fetch('steps').find { |s| s.fetch('env', {}).key?(prefix + 'KEY_ALIAS') }
      env = step.fetch('env').keys.to_h { |name| [name, 'fixture'] }
      env[prefix + (is_dev ? 'KEYSTORE_BASE64' : 'STORE_FILE')] = Base64.strict_encode64('fixture-keystore')
      properties = { 'storePassword64' => 'STORE_PASSWORD', 'keyAlias64' => 'KEY_ALIAS', 'keyPassword64' => 'KEY_PASSWORD' }
      properties.each_value { |key| env[prefix + key] = Base64.strict_encode64("test #{key}=$!") }
      Dir.mktmpdir do |dir|
        env['RUNNER_TEMP'] = dir
        setup = step.fetch('run').split(/if \[\[ "\$PLATFORM"|\.\/gradlew/, 2).first
        # Inspect the fixture before the Dev step's EXIT trap removes it.
        check = <<~BASH
          cat #{config}
          test "$(cat "$(sed -n 's/^storeFile=//p' #{config})")" = fixture-keystore
        BASH
        output, stderr, status = Open3.capture3(env, 'bash', '-c', setup + check, chdir: dir)
        assert status.success?, stderr
        values = output.lines.map { |line| line.chomp.split('=', 2) }.to_h
        properties.each { |property, key| assert_equal env.fetch(prefix + key), values.fetch(property) }
      end
    end
  end

  def test_dev_play_only_publishes_the_verified_dev_bundle_on_explicit_dispatch
    workflow = YAML.load_file(File.join(__dir__, '../workflows/build-dev.yml'))
    triggers = workflow['on'] || workflow.fetch(true) # YAML 1.1
    assert_equal ['workflow_dispatch'], triggers.keys
    platform = triggers.fetch('workflow_dispatch').fetch('inputs').fetch('platform')
    assert_equal 'android', platform.fetch('default')
    assert_includes platform.fetch('options'), 'android-play-bundle'
    assert_includes platform.fetch('options'), 'android-play-internal'
    assert_equal 'read', workflow.dig('permissions', 'contents')
    jobs = workflow.fetch('jobs')
    android = jobs.fetch('android')
    assert_includes android.fetch('if'), "inputs.platform == 'android-play-bundle'"
    deploy = jobs.fetch('deploy-dev-internal')
    assert_equal "github.event_name == 'workflow_dispatch' && inputs.platform == 'android-play-internal'", deploy.fetch('if')
    assert_equal %w[prepare android], deploy.fetch('needs')
    refute deploy.dig('concurrency', 'cancel-in-progress')
    refute_includes workflow.to_s, 'secrets.SPORTSAUCE_PACKAGE_NAME'
    jobs.except('deploy-dev-internal').each_value do |job|
      refute_includes job.to_s, 'SPORTSAUCE_SERVICE_ACCOUNT_JSON'
      refute_includes job.to_s, 'upload-google-play'
    end
    steps = android.fetch('steps')
    build = steps.find { |step| step.fetch('run', '').include?('bundleDevGooglePlayRelease') }
    assert_equal '${{ inputs.platform }}', build.dig('env', 'PLATFORM')
    script = build.fetch('run')
    assert_includes script, 'verify_android_manifest.py devGooglePlayRelease --verify-tracer'
    assert_includes script, 'verify_play_updater_mapping.py'
    assert_includes script, '--source .github/whatsnew/dev'
    assert_includes script, 'cp "$RUNNER_TEMP/play-notes/whatsnew-ru-RU" play-dev/whatsnew/'
    assert_includes script, 'jarsigner -verify'
    assert_includes script, 'keytool'
    refute_includes script, 'bundleProd'
    assert Open3.capture3('bash', '-n', stdin_data: script).last.success?
    artifact = steps.find { |s| s.dig('with', 'path') == 'play-dev/' }
    assert_operator steps.index(build), :<, steps.index(artifact)
    assert_equal 'actions/upload-artifact@v4', artifact.fetch('uses')
    assert_equal "inputs.platform == 'android-play-bundle' || inputs.platform == 'android-play-internal'", artifact.fetch('if')
    assert_equal 'error', artifact.dig('with', 'if-no-files-found')
    publish_steps = deploy.fetch('steps')
    assert_equal artifact.dig('with', 'name'), publish_steps.first.dig('with', 'name')
    upload = publish_steps.find { |s| s.fetch('uses', '').start_with?('r0adkll/upload-google-play@') }
    assert_equal 'com.markettwits.sportsouce.dev', upload.dig('with', 'packageName')
    assert_equal 'internal', upload.dig('with', 'track')
    assert_equal 'completed', upload.dig('with', 'status')
    assert_equal 'play-dev/app-android-dev-googlePlay-release.aab', upload.dig('with', 'releaseFiles')
    assert_equal 'always()', publish_steps.last.fetch('if')
  end

  def test_dev_bundle_verification_skips_mapping_upload_and_requires_tracer
    android = YAML.load_file(File.join(__dir__, '../workflows/build-dev.yml')).fetch('jobs').fetch('android')
    step = android.fetch('steps').find { |s| s.fetch('run', '').include?('bundleDevGooglePlayRelease') }
    env = step.fetch('env').keys.to_h { |name| [name, Base64.strict_encode64('fixture')] }
    Dir.mktmpdir do |dir|
      env['RUNNER_TEMP'] = dir
      env['PLATFORM'] = 'android-play-bundle'
      # Stop at the Gradle invocation to inspect its arguments without building or uploading.
      wrapper = File.join(dir, 'gradlew')
      File.write(wrapper, "#!/bin/bash\nprintf '%s\\n' \"$@\"\nexit 42\n")
      FileUtils.chmod(0o700, wrapper)
      out, err, status = Open3.capture3(env, 'bash', '-c', step.fetch('run'), chdir: dir)
      assert_equal 42, status.exitstatus, err
      assert_equal %w[:instances:app-android:bundleDevGooglePlayRelease --no-configuration-cache
                      -x :instances:app-android:uploadTracerMappingForDevGooglePlayRelease], out.lines.map(&:chomp)
      refute File.exist?(File.join(dir, 'sportsauce-dev.jks'))
      refute File.exist?(File.join(dir, 'secrets.dev.properties'))

      %w[SPORTSAUCE_DEV_TRACER_APPLICATION_TOKEN SPORTSAUCE_DEV_TRACER_PLUGIN_TOKEN].each do |name|
        out, err, status = Open3.capture3(env.merge(name => ''), 'bash', '-c', step.fetch('run'), chdir: dir)
        assert_equal 1, status.exitstatus, err
        assert_includes out, name
      end
    end
  end

  def test_dev_play_rejects_an_unexpected_service_account_without_logging_key
    jobs = YAML.load_file(File.join(__dir__, '../workflows/build-dev.yml')).fetch('jobs')
    step = jobs.fetch('deploy-dev-internal').fetch('steps').find { |s| s.dig('env', 'PLAY_KEY_BASE64') }
    assert_equal '${{ secrets.SPORTSAUCE_SERVICE_ACCOUNT_JSON }}', step.dig('env', 'PLAY_KEY_BASE64')
    Dir.mktmpdir do |dir|
      fixture = '{"type":"service_account","client_email":"other@example.org","private_key":"-----BEGIN PRIVATE KEY-----fixture"}'
      env = { 'RUNNER_TEMP' => dir, 'PLAY_KEY_BASE64' => Base64.strict_encode64(fixture) }
      out, err, status = Open3.capture3(env, 'bash', '-c', step.fetch('run'), chdir: dir)
      refute status.success?
      assert_includes out, 'differs from the verified release account'
      refute_includes out + err, 'fixture'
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

  def test_each_channel_builds_and_validates_its_own_artifact
    {
      'build-android-google-play-release' => ['bundleProdGooglePlayRelease', 'prodGooglePlayRelease', 'android-aab'],
      'build-android-github-release' => ['assembleProdGithubRelease', 'prodGithubRelease', 'android-apk'],
    }.each do |job, (task, variant, artifact)|
      steps = @jobs.fetch(job).fetch('steps')
      assert steps.any? { |step| step.fetch('run', '').include?(task) }
      assert steps.any? { |step| step.fetch('run', '').include?("verify_android_manifest.py #{variant}") }
      upload = steps.find { |step| step.dig('with', 'name') == artifact }
      assert_equal 'error', upload.fetch('with').fetch('if-no-files-found')
    end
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
    gate = steps.index { |step| step['name'] == 'Verify GitHub APK package and version' }
    upload = steps.index { |step| step.dig('with', 'name') == 'android-apk' }
    refute_nil gate
    assert_operator gate, :<, upload
    assert_includes steps[gate].fetch('run'), 'verify_github_apk.py'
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
