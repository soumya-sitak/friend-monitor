const { S3Client, PutObjectCommand, GetObjectCommand, CreateBucketCommand, HeadBucketCommand } = require("@aws-sdk/client-s3");
const { v4: uuidv4 } = require("uuid");

const bucket = process.env.MINIO_BUCKET || "friend-monitor";
const useSsl = process.env.MINIO_USE_SSL === "true";

const s3 = new S3Client({
  region: "us-east-1",
  endpoint: `http${useSsl ? "s" : ""}://${process.env.MINIO_ENDPOINT}:${process.env.MINIO_PORT}`,
  forcePathStyle: true,
  credentials: {
    accessKeyId: process.env.MINIO_ACCESS_KEY,
    secretAccessKey: process.env.MINIO_SECRET_KEY,
  },
});

async function ensureBucket() {
  try {
    await s3.send(new HeadBucketCommand({ Bucket: bucket }));
  } catch {
    await s3.send(new CreateBucketCommand({ Bucket: bucket }));
  }
}

async function uploadMedia(buffer, mediaType, userId) {
  const key = `${userId}/${mediaType}/${uuidv4()}`;
  await s3.send(
    new PutObjectCommand({
      Bucket: bucket,
      Key: key,
      Body: buffer,
      ContentType: mediaType === "image" ? "image/jpeg" : "audio/m4a",
    })
  );
  return key;
}

async function getMediaBuffer(key) {
  const response = await s3.send(
    new GetObjectCommand({ Bucket: bucket, Key: key })
  );
  const chunks = [];
  for await (const chunk of response.Body) {
    chunks.push(chunk);
  }
  return Buffer.concat(chunks);
}

module.exports = { ensureBucket, uploadMedia, getMediaBuffer, bucket };
