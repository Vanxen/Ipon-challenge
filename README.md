# Ipon Challenge
Offline savings tracker (Kotlin, Compose, Room).

## Termux
    termux-setup-storage   # first time only
    unzip -o ~/storage/downloads/Ipon-Challenge-Project.zip -d ~/ipon-tmp
    cd ~/YOUR-REPOSITORY
    cp -ai ~/ipon-tmp/Ipon-Challenge/. .   # asks before overwriting
    git status
    git add .
    git commit -m "Build Ipon Challenge Android app"
    git push

## Build and APK
    gh auth login          # if not signed in
    gh run list --limit 5
    gh run watch --exit-status
    gh run download -n Ipon-Challenge-APK

The workflow builds on pushes to `main`. On another branch, change `branches: [main]` in the workflow to its name.
If the build fails: `gh run view --log-failed`
