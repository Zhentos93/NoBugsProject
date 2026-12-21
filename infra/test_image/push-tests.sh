#!/usr/bin/env bash
set -euo pipefail

IMAGE_NAME=${IMAGE_NAME:-nbank-tests}
TAG=${1:-1.0.0}
DOCKERHUB_USERNAME=${DOCKERHUB_USERNAME:-zhentos93}
if [[ ! $DOCKERHUB_USERNAME =~ ^[a-z0-9]+$ ||
      ! $IMAGE_NAME =~ ^[a-z0-9][a-z0-9._-]*$ ||
      ! $TAG =~ ^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$ || $TAG == latest ]]; then
    echo "Проверьте имя пользователя, образ и версию (например, 1.0.0)." >&2
    exit 2
fi

# Оба тега должны указывать на одну сборку даже при параллельной пересборке.
image_id=$(docker image inspect --format '{{.Id}}' "$IMAGE_NAME:latest")
repository="$DOCKERHUB_USERNAME/$IMAGE_NAME"

if [[ -z ${DOCKERHUB_TOKEN:-} ]]; then
    if [[ ! -t 0 ]]; then
        echo "Задайте DOCKERHUB_TOKEN или запустите скрипт в терминале." >&2
        exit 1
    fi
    read -rs -p "Введите Access Token Docker Hub: " DOCKERHUB_TOKEN
    echo
fi
: "${DOCKERHUB_TOKEN:?Токен не должен быть пустым}"
printf '%s\n' "$DOCKERHUB_TOKEN" | docker login --username "$DOCKERHUB_USERNAME" --password-stdin
unset DOCKERHUB_TOKEN

for tag in "$TAG" latest; do
    docker tag "$image_id" "docker.io/$repository:$tag"
    docker push "docker.io/$repository:$tag"
done

echo "Репозиторий: https://hub.docker.com/r/$repository"
echo "docker pull $repository:$TAG"
echo "docker pull $repository:latest"
