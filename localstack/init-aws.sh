#!/bin/bash
awslocal sqs create-queue --queue-name fleet-utilization-events
awslocal sqs create-queue --queue-name fleet-telematics-inbound
awslocal s3 mb s3://fleet-utilization-reports
