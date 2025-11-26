#!/bin/bash
set -e

echo "Installing Docker..."
sudo apt-get update
sudo apt-get install -y docker.io
sudo systemctl start docker
sudo systemctl enable docker

echo "Installing AWS CLI..."
sudo apt-get install -y awscli

echo "Configuring AWS credentials..."
mkdir -p ~/.aws
cat > ~/.aws/credentials << 'EOF'
[default]
aws_access_key_id = YOUR_ACCESS_KEY_ID
aws_secret_access_key = YOUR_SECRET_ACCESS_KEY
EOF

cat > ~/.aws/config << 'EOF'
[default]
region = us-east-1
output = json
EOF

echo "Logging into ECR..."
aws ecr get-login-password --region us-east-1 | sudo docker login --username AWS --password-stdin 310754794219.dkr.ecr.us-east-1.amazonaws.com

echo "Pulling Docker image..."
sudo docker pull 310754794219.dkr.ecr.us-east-1.amazonaws.com/naval-clash-server:latest

echo "Running container..."
sudo docker run -d -p 8080:8080 -e PORT=8080 --name naval-clash-server 310754794219.dkr.ecr.us-east-1.amazonaws.com/naval-clash-server:latest

echo "Deployment complete!"
echo "Server is running on port 8080"
sudo docker logs naval-clash-server
