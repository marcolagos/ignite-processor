#!/usr/bin/env python3

import sys
import json
import os
import traceback
from pathlib import Path
from typing import Dict, Any, Optional

def parse_file(file_path: str) -> Dict[str, Any]:
    try:
        try:
            from unstructured.partition.auto import partition
        except ImportError as e:
            return {
                "success": False,
                "error": f"Unstructured library not installed: {str(e)}",
                "text": "",
                "metadata": {}
            }

        if not os.path.exists(file_path):
            return {
                "success": False,
                "error": f"File not found: {file_path}",
                "text": "",
                "metadata": {}
            }

        file_stat = os.stat(file_path)
        file_name = os.path.basename(file_path)
        file_ext = Path(file_path).suffix.lower()

        try:
            elements = partition(
                filename=file_path,
                strategy="auto",
                include_page_breaks=True,
                include_metadata=True
            )

            text_parts = []
            metadata_list = []
            
            for element in elements:
                if hasattr(element, 'text'):
                    text_parts.append(str(element.text))
                elif hasattr(element, '__str__'):
                    text_parts.append(str(element))

                if hasattr(element, 'metadata'):
                    elem_metadata = {}
                    if hasattr(element.metadata, 'to_dict'):
                        elem_metadata = element.metadata.to_dict()
                    elif hasattr(element.metadata, '__dict__'):
                        elem_metadata = element.metadata.__dict__

                    elem_metadata = {
                        k: v for k, v in elem_metadata.items() 
                        if v is not None and not k.startswith('_')
                    }
                    
                    if elem_metadata:
                        metadata_list.append(elem_metadata)

            full_text = "\n\n".join(text_parts)

            response_metadata = {
                "file_name": file_name,
                "file_extension": file_ext,
                "file_size_bytes": file_stat.st_size,
                "elements_count": len(elements),
                "text_length": len(full_text)
            }

            if metadata_list:
                page_numbers = set()
                for m in metadata_list:
                    if 'page_number' in m:
                        page_numbers.add(m['page_number'])
                
                if page_numbers:
                    response_metadata['page_count'] = len(page_numbers)
                    response_metadata['pages'] = sorted(list(page_numbers))
            
            return {
                "success": True,
                "text": full_text,
                "metadata": response_metadata,
                "error": None
            }
            
        except Exception as parse_error:
            error_msg = f"Failed to parse file: {str(parse_error)}"
            error_details = traceback.format_exc()
            
            return {
                "success": False,
                "error": error_msg,
                "error_details": error_details,
                "text": "",
                "metadata": {
                    "file_name": file_name,
                    "file_extension": file_ext,
                    "file_size_bytes": file_stat.st_size
                }
            }
            
    except Exception as e:
        error_msg = f"Unexpected error: {str(e)}"
        error_details = traceback.format_exc()
        
        return {
            "success": False,
            "error": error_msg,
            "error_details": error_details,
            "text": "",
            "metadata": {}
        }

def main():
    """Main entry point for the script."""

    if len(sys.argv) != 2:
        result = {
            "success": False,
            "error": "Usage: python llama_parser.py <file_path>",
            "text": "",
            "metadata": {}
        }
        print(json.dumps(result, indent=2))
        sys.exit(1)
    
    file_path = sys.argv[1]
    result = parse_file(file_path)
    print(json.dumps(result, indent=2, ensure_ascii=False))
    sys.exit(0 if result.get("success", False) else 1)

if __name__ == "__main__":
    main()