#!/usr/bin/env python3

import json
import os
import sys
import time
import glob
import re
import hashlib
import argparse
import subprocess
from datetime import datetime
from pathlib import Path
from typing import Dict, List, Optional, Any, Tuple
from dataclasses import dataclass, field
from concurrent.futures import ThreadPoolExecutor, as_completed

class Colors:
    RED = '\033[0;31m'
    GREEN = '\033[0;32m'
    YELLOW = '\033[1;33m'
    BLUE = '\033[0;34m'
    MAGENTA = '\033[0;35m'
    CYAN = '\033[0;36m'
    NC = '\033[0m'

@dataclass
class TestResult:
    """Represents the result of a single test execution"""
    file_path: str
    job_id: str
    success: bool
    duration: float
    s3_key: str
    response: Optional[Dict[str, Any]] = None
    error: Optional[str] = None
    
    def to_dict(self) -> Dict[str, Any]:
        return {
            'file_path': self.file_path,
            'job_id': self.job_id,
            'success': self.success,
            'duration': self.duration,
            's3_key': self.s3_key,
            'response': self.response,
            'error': self.error
        }

class Logger:
    """Handles colored console output with different log levels"""
    
    def __init__(self, verbose: bool = True, debug: bool = False):
        self.verbose = verbose
        self.debug_enabled = debug
    
    def info(self, message: str):
        if self.verbose:
            timestamp = datetime.now().strftime('%Y-%m-%d %H:%M:%S')
            print(f"{Colors.GREEN}[{timestamp}]{Colors.NC} {message}")
    
    def debug(self, message: str):
        if self.debug_enabled:
            timestamp = datetime.now().strftime('%Y-%m-%d %H:%M:%S')
            print(f"{Colors.BLUE}[DEBUG {timestamp}]{Colors.NC} {message}")
    
    def warning(self, message: str):
        timestamp = datetime.now().strftime('%Y-%m-%d %H:%M:%S')
        print(f"{Colors.YELLOW}[WARNING]{Colors.NC} {message}")
    
    def error(self, message: str):
        timestamp = datetime.now().strftime('%Y-%m-%d %H:%M:%S')
        print(f"{Colors.RED}[ERROR]{Colors.NC} {message}", file=sys.stderr)
    
    def success(self, message: str):
        print(f"{Colors.GREEN}✓{Colors.NC} {message}")
    
    def failure(self, message: str):
        print(f"{Colors.RED}✗{Colors.NC} {message}")
    
    def header(self, message: str):
        print(f"\n{Colors.CYAN}{'=' * 60}{Colors.NC}")
        print(f"{Colors.CYAN}{message}{Colors.NC}")
        print(f"{Colors.CYAN}{'=' * 60}{Colors.NC}")

class TestConfig:
    """Manages test configuration from JSON file"""
    
    def __init__(self, config_path: str, override_name: Optional[str] = None):
        self.config_path = config_path
        self.config = self._load_config()
        if override_name:
            self._apply_override(override_name)
    
    def _load_config(self) -> Dict[str, Any]:
        """Load and validate JSON configuration"""
        if not os.path.exists(self.config_path):
            raise FileNotFoundError(f"Configuration file not found: {self.config_path}")
        
        with open(self.config_path, 'r') as f:
            config = json.load(f)
        
        required_fields = ['aws', 's3', 'grpc', 'test_files', 'options']
        for field in required_fields:
            if field not in config:
                raise ValueError(f"Missing required field in config: {field}")
        
        return config
    
    def _apply_override(self, override_name: str):
        """Apply configuration overrides"""
        if 'overrides' not in self.config or override_name not in self.config['overrides']:
            raise ValueError(f"Override configuration '{override_name}' not found")
        
        override = self.config['overrides'][override_name]
        
        def deep_merge(base: dict, override: dict):
            for key, value in override.items():
                if key in base and isinstance(base[key], dict) and isinstance(value, dict):
                    deep_merge(base[key], value)
                else:
                    base[key] = value
        
        deep_merge(self.config, override)
    
    def get_test_files(self) -> List[str]:
        """Get list of files to test based on patterns"""
        files = []
        for test_group in self.config['test_files']:
            if not test_group.get('enabled', True):
                continue
            
            for pattern in test_group.get('patterns', []):
                matched_files = glob.glob(pattern, recursive=True)
                files.extend(matched_files)
        
        return list(dict.fromkeys(files))
    
    @property
    def aws_config(self) -> Dict[str, Any]:
        return self.config['aws']
    
    @property
    def s3_config(self) -> Dict[str, Any]:
        return self.config['s3']
    
    @property
    def grpc_config(self) -> Dict[str, Any]:
        return self.config['grpc']
    
    @property
    def options(self) -> Dict[str, Any]:
        return self.config['options']

class S3Manager:
    """Handles S3 operations for test files"""
    
    def __init__(self, config: TestConfig, logger: Logger):
        self.config = config
        self.logger = logger
        self.aws_config = config.aws_config
        self.s3_config = config.s3_config
        
    def _get_aws_command(self) -> List[str]:
        """Build AWS CLI command with proper configuration"""
        cmd = ['aws', 's3']
        
        if self.aws_config.get('profile'):
            cmd.extend(['--profile', self.aws_config['profile']])
        
        if self.aws_config.get('endpoint_url'):
            cmd.extend(['--endpoint-url', self.aws_config['endpoint_url']])
        
        if self.aws_config.get('region'):
            os.environ['AWS_REGION'] = self.aws_config['region']
        
        if self.aws_config.get('credentials'):
            os.environ['AWS_ACCESS_KEY_ID'] = self.aws_config['credentials']['access_key_id']
            os.environ['AWS_SECRET_ACCESS_KEY'] = self.aws_config['credentials']['secret_access_key']
        
        return cmd
    
    def ensure_bucket_exists(self) -> bool:
        """Create S3 bucket if it doesn't exist"""
        if not self.s3_config.get('create_bucket_if_missing', True):
            return True
        
        bucket = self.s3_config['bucket']
        cmd = self._get_aws_command()
        cmd[1] = 's3api'
        cmd.extend(['head-bucket', '--bucket', bucket])
        
        self.logger.debug(f"Checking if bucket exists: {bucket}")
        
        result = subprocess.run(cmd, capture_output=True, text=True)
        
        if result.returncode != 0:
            self.logger.info(f"Creating S3 bucket: {bucket}")
            cmd = self._get_aws_command()
            cmd.extend(['mb', f"s3://{bucket}"])
            
            result = subprocess.run(cmd, capture_output=True, text=True)
            if result.returncode != 0:
                self.logger.error(f"Failed to create bucket: {result.stderr}")
                return False
            
            self.logger.success(f"Bucket created: {bucket}")
        else:
            self.logger.debug(f"Bucket already exists: {bucket}")
        
        return True
    
    def upload_file(self, file_path: str) -> Optional[str]:
        """Upload file to S3 and return the S3 key"""
        if not os.path.exists(file_path):
            self.logger.error(f"File not found: {file_path}")
            return None
        
        file_name = os.path.basename(file_path)
        timestamp = datetime.now().strftime('%Y%m%d-%H%M%S')
        s3_key = f"{self.s3_config['key_prefix']}/{timestamp}-{file_name}"
        
        bucket = self.s3_config['bucket']
        s3_url = f"s3://{bucket}/{s3_key}"
        
        cmd = self._get_aws_command()
        cmd.extend(['cp', file_path, s3_url])
        
        self.logger.debug(f"Uploading {file_path} to {s3_url}")
        
        result = subprocess.run(cmd, capture_output=True, text=True)
        
        if result.returncode != 0:
            self.logger.error(f"Failed to upload file: {result.stderr}")
            return None
        
        self.logger.debug(f"File uploaded successfully: {s3_key}")
        return s3_key
    
    def delete_file(self, s3_key: str) -> bool:
        """Delete file from S3"""
        bucket = self.s3_config['bucket']
        s3_url = f"s3://{bucket}/{s3_key}"
        
        cmd = self._get_aws_command()
        cmd.extend(['rm', s3_url])
        
        self.logger.debug(f"Deleting {s3_url}")
        
        result = subprocess.run(cmd, capture_output=True, text=True)
        
        if result.returncode != 0:
            self.logger.error(f"Failed to delete file: {result.stderr}")
            return False
        
        self.logger.debug(f"File deleted successfully: {s3_key}")
        return True

class GrpcClient:
    """Handles gRPC communication with Ignite Processor"""
    
    # File type enum mapping
    FILE_TYPE_MAP = {
        '.pdf': 'PDF',
        '.docx': 'DOCX',
        '.txt': 'TXT',
        '.pptx': 'PPTX',
        '.jpg': 'OCR',
        '.jpeg': 'OCR',
        '.png': 'OCR',
        '.tiff': 'OCR',
        '.tif': 'OCR',
        '.bmp': 'OCR'
    }
    
    def __init__(self, config: TestConfig, logger: Logger):
        self.config = config
        self.logger = logger
        self.grpc_config = config.grpc_config
    
    def _get_file_type(self, file_path: str) -> str:
        """Determine file type from extension"""
        ext = os.path.splitext(file_path)[1].lower()
        return self.FILE_TYPE_MAP.get(ext, 'PDF')  # Default to PDF if unknown
    
    def _generate_job_id(self) -> str:
        """Generate unique job ID"""
        prefix = self.config.options.get('generate_job_id_prefix', 'test')
        timestamp = int(time.time())
        random_suffix = hashlib.md5(str(timestamp).encode()).hexdigest()[:8]
        return f"{prefix}-{timestamp}-{random_suffix}"
    
    def call_service(self, s3_key: str, file_path: str) -> Tuple[bool, Optional[Dict[str, Any]], Optional[str]]:
        """Call gRPC service and return success status, response, and error"""
        file_size = os.path.getsize(file_path)
        job_id = self._generate_job_id()
        file_type = self._get_file_type(file_path)
        
        request = {
            "jobId": job_id,
            "bucket": self.config.s3_config['bucket'],
            "key": s3_key,
            "fileType": file_type,
            "fileSizeBytes": str(file_size)
        }
        
        host = self.grpc_config['host']
        port = self.grpc_config['port']
        service = self.grpc_config['service']
        method = self.grpc_config['method']
        
        cmd = [
            'grpcurl',
            '-plaintext',
            '-d', json.dumps(request),
            f"{host}:{port}",
            f"{service}/{method}"
        ]
        
        self.logger.debug(f"Calling gRPC service: {service}/{method}")
        self.logger.debug(f"File type detected: {file_type}")
        self.logger.debug(f"Request: {json.dumps(request, indent=2)}")
        
        result = subprocess.run(cmd, capture_output=True, text=True)
        
        if result.returncode == 0:
            try:
                response = json.loads(result.stdout)
                self.logger.debug(f"Response: {json.dumps(response, indent=2)}")
                return True, response, None
            except json.JSONDecodeError:
                return True, {"raw_response": result.stdout}, None
        else:
            error_msg = result.stderr or result.stdout
            self.logger.debug(f"gRPC call failed: {error_msg}")
            return False, None, error_msg

class TestRunner:
    """Orchestrates test execution"""
    
    def __init__(self, config: TestConfig, logger: Logger):
        self.config = config
        self.logger = logger
        self.s3_manager = S3Manager(config, logger)
        self.grpc_client = GrpcClient(config, logger)
        self.results: List[TestResult] = []
    
    def run_single_test(self, file_path: str) -> TestResult:
        """Run test for a single file"""
        start_time = time.time()
        
        self.logger.info(f"Testing file: {file_path}")
        
        # Upload to S3
        s3_key = self.s3_manager.upload_file(file_path)
        if not s3_key:
            return TestResult(
                file_path=file_path,
                job_id="",
                success=False,
                duration=time.time() - start_time,
                s3_key="",
                error="Failed to upload file to S3"
            )
        
        # Call gRPC service
        success, response, error = self.grpc_client.call_service(s3_key, file_path)
        
        # Cleanup S3 if requested
        if self.config.options.get('cleanup_s3_after_test', False):
            self.s3_manager.delete_file(s3_key)
        
        duration = time.time() - start_time
        
        result = TestResult(
            file_path=file_path,
            job_id=response.get('jobId', '') if response else '',
            success=success,
            duration=duration,
            s3_key=s3_key,
            response=response,
            error=error
        )
        
        if success:
            self.logger.success(f"Test passed: {file_path} ({duration:.2f}s)")
        else:
            self.logger.failure(f"Test failed: {file_path} ({duration:.2f}s)")
            if error:
                self.logger.error(f"  Error: {error}")
        
        return result
    
    def run_tests(self, files: List[str]) -> List[TestResult]:
        """Run tests for multiple files"""
        if not files:
            self.logger.warning("No files to test")
            return []
        
        # Ensure bucket exists
        if not self.s3_manager.ensure_bucket_exists():
            self.logger.error("Failed to ensure S3 bucket exists")
            return []
        
        self.logger.header(f"Running tests for {len(files)} file(s)")
        
        if self.config.options.get('parallel_execution', False):
            max_workers = self.config.options.get('max_parallel_tests', 5)
            return self._run_parallel_tests(files, max_workers)
        else:
            return self._run_sequential_tests(files)
    
    def _run_sequential_tests(self, files: List[str]) -> List[TestResult]:
        """Run tests sequentially"""
        results = []
        for file_path in files:
            result = self.run_single_test(file_path)
            results.append(result)
            
            if not result.success and not self.config.options.get('continue_on_failure', True):
                self.logger.error("Stopping tests due to failure")
                break
        
        return results
    
    def _run_parallel_tests(self, files: List[str], max_workers: int) -> List[TestResult]:
        """Run tests in parallel"""
        results = []
        
        with ThreadPoolExecutor(max_workers=max_workers) as executor:
            future_to_file = {executor.submit(self.run_single_test, f): f for f in files}
            
            for future in as_completed(future_to_file):
                file_path = future_to_file[future]
                try:
                    result = future.result()
                    results.append(result)
                except Exception as e:
                    self.logger.error(f"Exception while testing {file_path}: {e}")
                    results.append(TestResult(
                        file_path=file_path,
                        job_id="",
                        success=False,
                        duration=0,
                        s3_key="",
                        error=str(e)
                    ))
        
        return results
    
    def print_summary(self, results: List[TestResult]):
        """Print test results summary"""
        self.logger.header("Test Summary")
        
        total = len(results)
        passed = sum(1 for r in results if r.success)
        failed = total - passed
        total_duration = sum(r.duration for r in results)
        
        print(f"Total tests: {total}")
        print(f"{Colors.GREEN}Passed: {passed}{Colors.NC}")
        print(f"{Colors.RED}Failed: {failed}{Colors.NC}")
        print(f"Total duration: {total_duration:.2f}s")
        
        if failed > 0:
            print(f"\n{Colors.RED}Failed tests:{Colors.NC}")
            for result in results:
                if not result.success:
                    print(f"  - {result.file_path}")
                    if result.error:
                        print(f"    Error: {result.error}")
        
        # Save results to file if requested
        if self.config.options.get('save_results_to_file', False):
            self._save_results(results)
    
    def _save_results(self, results: List[TestResult]):
        """Save test results to JSON file"""
        output_dir = self.config.options.get('results_output_dir', 'test-results')
        os.makedirs(output_dir, exist_ok=True)
        
        timestamp = datetime.now().strftime('%Y%m%d-%H%M%S')
        output_file = os.path.join(output_dir, f"results-{timestamp}.json")
        
        results_data = {
            'timestamp': timestamp,
            'config_file': self.config.config_path,
            'summary': {
                'total': len(results),
                'passed': sum(1 for r in results if r.success),
                'failed': sum(1 for r in results if not r.success),
                'total_duration': sum(r.duration for r in results)
            },
            'results': [r.to_dict() for r in results]
        }
        
        with open(output_file, 'w') as f:
            json.dump(results_data, f, indent=2)
        
        self.logger.info(f"Results saved to: {output_file}")

def main():
    """Main entry point"""
    parser = argparse.ArgumentParser(description='Test Ignite Processor with S3 integration')
    parser.add_argument('files', nargs='*', help='Specific files to test (overrides config patterns)')
    parser.add_argument('-c', '--config', default='test_config.json', help='Path to JSON config file')
    parser.add_argument('-o', '--override', help='Name of override configuration to apply')
    parser.add_argument('-v', '--verbose', action='store_true', help='Enable verbose output')
    parser.add_argument('-d', '--debug', action='store_true', help='Enable debug output')
    parser.add_argument('--dry-run', action='store_true', help='Show what would be tested without executing')
    parser.add_argument('--cleanup', action='store_true', help='Clean up S3 files after testing')
    parser.add_argument('--parallel', action='store_true', help='Run tests in parallel')
    
    args = parser.parse_args()
    
    # Find config file
    config_path = args.config
    if not os.path.isabs(config_path):
        # Check in script directory first
        script_dir = os.path.dirname(os.path.abspath(__file__))
        config_in_script_dir = os.path.join(script_dir, config_path)
        if os.path.exists(config_in_script_dir):
            config_path = config_in_script_dir
    
    try:
        # Load configuration
        config = TestConfig(config_path, args.override)
        
        # Override config with command line arguments
        if args.verbose:
            config.config['options']['verbose'] = True
        if args.debug:
            config.config['options']['debug'] = True
        if args.cleanup:
            config.config['options']['cleanup_s3_after_test'] = True
        if args.parallel:
            config.config['options']['parallel_execution'] = True
        
        # Initialize logger
        logger = Logger(
            verbose=config.options.get('verbose', True),
            debug=config.options.get('debug', False)
        )
        
        # Get files to test
        if args.files:
            # Use files from command line
            test_files = args.files
        else:
            # Use files from config patterns
            test_files = config.get_test_files()
        
        if not test_files:
            logger.error("No files to test. Check your configuration or provide files as arguments.")
            sys.exit(1)
        
        # Dry run mode
        if args.dry_run or config.options.get('dry_run', False):
            logger.header("Dry Run Mode")
            print(f"Configuration file: {config_path}")
            if args.override:
                print(f"Override applied: {args.override}")
            print(f"\nFiles to test ({len(test_files)}):")
            for f in test_files:
                print(f"  - {f}")
            print(f"\nS3 bucket: {config.s3_config['bucket']}")
            print(f"gRPC endpoint: {config.grpc_config['host']}:{config.grpc_config['port']}")
            print(f"gRPC service: {config.grpc_config['service']}/{config.grpc_config['method']}")
            sys.exit(0)
        
        # Run tests
        runner = TestRunner(config, logger)
        results = runner.run_tests(test_files)
        
        # Print summary
        runner.print_summary(results)
        
        # Exit with appropriate code
        sys.exit(0 if all(r.success for r in results) else 1)
        
    except Exception as e:
        import traceback
        print(f"{Colors.RED}[ERROR]{Colors.NC} {e}", file=sys.stderr)
        if '--debug' in sys.argv:
            traceback.print_exc()
        sys.exit(1)

if __name__ == '__main__':
    main()