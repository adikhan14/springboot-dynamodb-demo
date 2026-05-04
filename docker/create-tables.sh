#!/bin/bash

set -e

export AWS_ACCESS_KEY_ID=dummy
export AWS_SECRET_ACCESS_KEY=dummy

ENDPOINT="http://localhost:8000"
REGION="us-east-1"

echo "Creating DynamoDB tables..."

aws dynamodb create-table \
  --table-name user \
  --attribute-definitions AttributeName=id,AttributeType=S AttributeName=country,AttributeType=S \
  --key-schema AttributeName=id,KeyType=HASH \
  --global-secondary-indexes '[{"IndexName":"country-index","KeySchema":[{"AttributeName":"country","KeyType":"HASH"}],"Projection":{"ProjectionType":"ALL"}}]' \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url $ENDPOINT --region $REGION \
  --query "TableDescription.TableStatus" --output text

aws dynamodb create-table \
  --table-name user-email \
  --attribute-definitions AttributeName=email,AttributeType=S \
  --key-schema AttributeName=email,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url $ENDPOINT --region $REGION \
  --query "TableDescription.TableStatus" --output text

aws dynamodb create-table \
  --table-name user-username \
  --attribute-definitions AttributeName=userName,AttributeType=S \
  --key-schema AttributeName=userName,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url $ENDPOINT --region $REGION \
  --query "TableDescription.TableStatus" --output text

aws dynamodb create-table \
  --table-name user-mobile \
  --attribute-definitions AttributeName=mobile,AttributeType=S \
  --key-schema AttributeName=mobile,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url $ENDPOINT --region $REGION \
  --query "TableDescription.TableStatus" --output text

echo "All tables created successfully."
